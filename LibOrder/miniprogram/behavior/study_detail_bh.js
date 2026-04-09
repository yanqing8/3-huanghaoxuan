const cloudHelper = require('../helper/cloud_helper.js');
const pageHelper = require('../helper/page_helper.js');
const MeetBiz = require('../biz/meet_biz.js');
const setting = require('../setting/setting.js');

module.exports = Behavior({
	data: {
		isLoad: false,
		room: null,
		tabCur: 0,
		mainCur: 0,
		verticalNavTop: 0,
		showMind: true,
		showTime: false,
		topShow: false,
		seatsLoading: false,
	},
	methods: {
		onLoad: function (options) {
			if (!pageHelper.getOptions(this, options)) return;
			this._loadDetail();
		},

		_loadDetail: async function () {
			let id = this.data.id;
			if (!id) return;
			let params = { id };
			let opt = { title: 'bar' };
			let room = await cloudHelper.callCloudData('study/room_view', params, opt);
			if (!room) {
				this.setData({ isLoad: null });
				return;
			}
			this.setData({
				isLoad: true,
				room,
				canNullTime: setting.MEET_CAN_NULL_TIME,
			});
		},

		_loadDaySeats: async function (dayIdx) {
			let room = this.data.room;
			if (!room || !room.STUDY_DAYS_SET || dayIdx >= room.STUDY_DAYS_SET.length) return;
			let dayItem = room.STUDY_DAYS_SET[dayIdx];
			if (dayItem._seatsLoaded) return;

			this.setData({ seatsLoading: true });
			try {
				let params = { roomId: this.data.id, day: dayItem.day };
				let result = await cloudHelper.callCloudData('study/room_day_seats', params, { title: 'bar' });
				if (result && result.times) {
					let key = 'room.STUDY_DAYS_SET[' + dayIdx + ']';
					let update = {};
					update[key + '.times'] = result.times;
					update[key + '._seatsLoaded'] = true;
					update['seatsLoading'] = false;
					this.setData(update);
				} else {
					this.setData({ seatsLoading: false });
				}
			} catch (ex) {
				console.log(ex);
				this.setData({ seatsLoading: false });
			}
		},

		onPullDownRefresh: async function () {
			await this._loadDetail();
			wx.stopPullDownRefresh();
		},

		bindSeatTap: async function (e) {
			let dayIdx = pageHelper.dataset(e, 'dayidx');
			let timeIdx = pageHelper.dataset(e, 'timeidx');
			let seatId = pageHelper.dataset(e, 'seatid');
			let day = this.data.room.STUDY_DAYS_SET[dayIdx].day;
			let tm = this.data.room.STUDY_DAYS_SET[dayIdx].times[timeIdx];
			if (tm.error) {
				return pageHelper.showModal('该时段无法预约，请换其它时段');
			}
			let seat = (tm.seats || []).find(s => s._id === seatId);
			if (!seat || !seat.free) {
				return pageHelper.showModal('该座位已被预约');
			}
			let roomId = this.data.id;
			let start = tm.start;
			let end = tm.end;
			let callback = async () => {
				try {
					let opts = { title: '请稍候' };
					let params = { roomId, day, start, end, seatId };
					await cloudHelper.callCloudSumbit('study/before_book_range', params, opts).then(() => {
						wx.navigateTo({
							url: `../join/study_join?id=${roomId}&day=${day}&start=${start}&end=${end}&seatId=${seatId}`,
						});
					});
				} catch (ex) {
					console.log(ex);
				}
			};
			MeetBiz.subscribeMessageMeet(callback);
		},

		url: function (e) {
			pageHelper.url(e, this);
		},

		onPageScroll: function (e) {
			pageHelper.showTopBtn(e, this);
			if (e.scrollTop > 100) {
				this.setData({ topShow: true });
			} else {
				this.setData({ topShow: false });
			}
		},

		bindTopTap: function () {
			wx.pageScrollTo({ scrollTop: 0 });
		},

		bindTabSelectTap: function (e) {
			let idx = pageHelper.dataset(e, 'idx');
			this.setData({
				tabCur: idx,
				mainCur: idx,
				verticalNavTop: (idx - 1) * 50,
			});
			this._loadDaySeats(idx);
		},

		bindShowMindTap: function () {
			this.setData({ showMind: true, showTime: false });
		},

		bindShowTimeTap: function () {
			this.setData({ showMind: false, showTime: true });
			if (this.data.room && this.data.room.STUDY_DAYS_SET && this.data.room.STUDY_DAYS_SET.length > 0) {
				this._loadDaySeats(this.data.tabCur);
			}
		},
	},
});
