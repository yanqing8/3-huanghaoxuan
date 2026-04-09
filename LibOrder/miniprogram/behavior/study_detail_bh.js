const pageHelper = require('../helper/page_helper.js');
const cloudHelper = require('../helper/cloud_helper.js');
const setting = require('../setting/setting.js');

function fmtDate(d) {
	const y = d.getFullYear();
	const m = String(d.getMonth() + 1).padStart(2, '0');
	const dd = String(d.getDate()).padStart(2, '0');
	return y + '-' + m + '-' + dd;
}

function daysInMonth(y, m) {
	return new Date(y, m + 1, 0).getDate();
}

const WEEK_NAMES = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];

module.exports = Behavior({
	data: {
		isLoad: false,
		room: null,
		showMind: true,
		showTime: false,
		seatsLoading: false,

		calOffset: 0,
		calTitle: '',
		calCells: [],
		selectedDay: '',
		selectedDayLabel: '',
		dayTimes: [],
		hasDayData: false,
	},
	methods: {
		onLoad: function (options) {
			if (!pageHelper.getOptions(this, options)) return;
			this._loadDetail();
		},

		_loadDetail: async function () {
			const id = this.data.id;
			if (!id) return;
			try {
				const room = await cloudHelper.callApi('GET', '/api/study/room/' + id, null, { hint: false });
				if (room) {
					if (Array.isArray(room.ROOM_CONTENT)) {
						room.ROOM_CONTENT.forEach(function (item) {
							if (item.type === 'img' && item.val) item.val = setting.fixUrl(item.val);
						});
					}
					const today = fmtDate(new Date());
					this.setData({ isLoad: true, room, selectedDay: today });
					this._buildCalendar();
				}
			} catch (err) {
				console.warn('[study/room]', err);
			}
		},

		_buildCalendar: function () {
			const now = new Date();
			const todayStr = fmtDate(now);
			const d = new Date(now.getFullYear(), now.getMonth() + this.data.calOffset, 1);
			const year = d.getFullYear();
			const month = d.getMonth();
			const firstDay = d.getDay();
			const total = daysInMonth(year, month);

			const cells = [];
			for (let i = 0; i < firstDay; i++) cells.push({ day: 0, dateStr: '', idx: 'e' + i });
			for (let day = 1; day <= total; day++) {
				const dt = new Date(year, month, day);
				const ds = fmtDate(dt);
				cells.push({
					day,
					dateStr: ds,
					selected: ds === this.data.selectedDay,
					today: ds === todayStr,
					past: ds < todayStr,
					idx: ds,
				});
			}

			const sel = this.data.selectedDay;
			const selDate = new Date(sel + 'T00:00:00');
			const label = (selDate.getMonth() + 1) + '月' + selDate.getDate() + '日 ' + WEEK_NAMES[selDate.getDay()];

			this.setData({
				calTitle: year + '年' + (month + 1) + '月',
				calCells: cells,
				selectedDayLabel: label,
			});
		},

		_updateSelection: function (newDate) {
			const oldDate = this.data.selectedDay;
			const cells = this.data.calCells;
			const patch = {};

			for (let i = 0; i < cells.length; i++) {
				if (cells[i].dateStr === oldDate && cells[i].selected) {
					patch['calCells[' + i + '].selected'] = false;
				}
				if (cells[i].dateStr === newDate && !cells[i].selected) {
					patch['calCells[' + i + '].selected'] = true;
				}
			}

			const selDate = new Date(newDate + 'T00:00:00');
			patch.selectedDay = newDate;
			patch.selectedDayLabel = (selDate.getMonth() + 1) + '月' + selDate.getDate() + '日 ' + WEEK_NAMES[selDate.getDay()];
			patch.seatsLoading = true;
			return patch;
		},

		bindCalPrev: function () {
			this.setData({ calOffset: this.data.calOffset - 1 });
			this._buildCalendar();
		},

		bindCalNext: function () {
			this.setData({ calOffset: this.data.calOffset + 1 });
			this._buildCalendar();
		},

		bindCalDayTap: function (e) {
			const date = e.currentTarget.dataset.date;
			if (!date) return;
			const todayStr = fmtDate(new Date());
			if (date < todayStr) return;
			if (date === this.data.selectedDay) return;

			const patch = this._updateSelection(date);
			this.setData(patch);
			this._loadDaySeats();
		},

		_loadDaySeats: async function () {
			const room = this.data.room;
			if (!room) return;
			const day = this.data.selectedDay;
			if (!day) return;
			if (!this.data.seatsLoading) {
				this.setData({ seatsLoading: true });
			}
			try {
				const res = await cloudHelper.callApi('GET',
					'/api/study/room/' + this.data.id + '/day-seats',
					{ day }, { hint: false });
				if (this.data.selectedDay !== day) return;
				if (res && res.times) {
					const times = res.times;
					for (let t of times) {
						if (t.seats) {
							const freeCount = t.seats.filter(s => s.free).length;
							t.seatSummary = freeCount + '座';
						}
					}
					this.setData({ dayTimes: times, seatsLoading: false, hasDayData: true });
				} else {
					this.setData({ dayTimes: [], seatsLoading: false, hasDayData: true });
				}
			} catch (err) {
				console.warn('[study/day-seats]', err);
				if (this.data.selectedDay === day) {
					this.setData({ dayTimes: [], seatsLoading: false, hasDayData: true });
				}
			}
		},

		onPullDownRefresh: function () {
			this._loadDetail();
			wx.stopPullDownRefresh();
		},

		bindSeatTap: function (e) {
			if (this.data.seatsLoading) return;
			const timeIdx = pageHelper.dataset(e, 'timeidx');
			const seatId = pageHelper.dataset(e, 'seatid');
			const day = this.data.selectedDay;
			const tm = this.data.dayTimes[timeIdx];
			if (!tm) return;
			if (tm.error) {
				return pageHelper.showModal('该时段已结束，无法预约');
			}
			const seat = (tm.seats || []).find((s) => s._id === seatId);
			if (!seat) return;
			if (seat.status === 'booked') {
				return pageHelper.showModal('该座位已约满，请选择其他座位');
			}
			if (seat.status === 'expired' || seat.status === 'disabled') {
				return pageHelper.showModal('该座位当前不可用');
			}
			if (!seat.free) {
				return pageHelper.showModal('该座位不可预约');
			}
			const roomId = this.data.id;
			wx.navigateTo({
				url: `../join/study_join?id=${roomId}&day=${day}&start=${tm.start}&end=${tm.end}&seatId=${seatId}`,
			});
		},

		url: function (e) {
			pageHelper.url(e, this);
		},

		bindShowMindTap: function () {
			this.setData({ showMind: true, showTime: false });
		},

		bindShowTimeTap: function () {
			this.setData({ showMind: false, showTime: true });
			if (this.data.room && this.data.selectedDay) {
				this._loadDaySeats();
			}
		},
	},
});
