const cloudHelper = require('../helper/cloud_helper.js');
const pageHelper = require('../helper/page_helper.js');
const MeetBiz = require('../biz/meet_biz.js');

const TOTAL = 1440;
const MIN_GAP = 10;
const SNAP = 5;

module.exports = Behavior({
	data: {
		isLoad: false,
		seatId: '',
		day: '',
		start: '00:00',
		end: '00:00',
		startMinute: 0,
		endMinute: 0,
		slotStartMinute: 0,
		slotEndMinute: 1440,
		canBook: true,
		greenLeftPct: 0,
		greenWidthPct: 100,
		yellowLeftPct: 0,
		yellowWidthPct: 0,
		startPct: 0,
		endPct: 100,
		ticks: [],
		meet: {}
	},
	methods: {
		_snap: function (m) {
			return Math.round(m / SNAP) * SNAP;
		},
		_m2t: function (m) {
			m = Math.max(0, Math.min(TOTAL, m));
			let h = Math.floor(m / 60);
			let mm = m % 60;
			return (h < 10 ? '0' + h : '' + h) + ':' + (mm < 10 ? '0' + mm : '' + mm);
		},
		_t2m: function (s) {
			let p = (s || '00:00').split(':');
			return parseInt(p[0], 10) * 60 + parseInt(p[1], 10);
		},

		_buildTicks: function () {
			let arr = [];
			for (let m = 0; m <= TOTAL; m += 30) {
				let isHour = (m % 60 === 0);
				let h = m / 60;
				let showLabel = isHour && (h % 3 === 0);
				arr.push({
					pct: (m / TOTAL) * 100,
					label: showLabel ? this._m2t(m) : '',
					major: isHour
				});
			}
			return arr;
		},

		_syncUI: function () {
			let sm = this.data.startMinute;
			let em = this.data.endMinute;
			let ss = this.data.slotStartMinute;
			let se = this.data.slotEndMinute;
			this.setData({
				start: this._m2t(sm),
				end: this._m2t(em),
				greenLeftPct: (ss / TOTAL) * 100,
				greenWidthPct: ((se - ss) / TOTAL) * 100,
				yellowLeftPct: (sm / TOTAL) * 100,
				yellowWidthPct: ((em - sm) / TOTAL) * 100,
				startPct: (sm / TOTAL) * 100,
				endPct: (em / TOTAL) * 100,
			});
		},

		_initSlider: function (meet) {
			let ss = this._t2m(meet.slotStart || this.data.start);
			let se = this._t2m(meet.slotEnd || this.data.end);
			if (se <= ss) se = ss;
			let canBook = (se - ss) >= MIN_GAP;

			let sm = this._snap(this._t2m(this.data.start));
			let em = this._snap(this._t2m(this.data.end));
			if (sm < ss) sm = this._snap(Math.ceil(ss / SNAP) * SNAP);
			if (em > se) em = this._snap(Math.floor(se / SNAP) * SNAP);
			if (em - sm < MIN_GAP) {
				sm = this._snap(Math.ceil(ss / SNAP) * SNAP);
				em = sm + MIN_GAP;
				if (em > se) canBook = false;
			}

			this.setData({
				slotStartMinute: ss,
				slotEndMinute: se,
				startMinute: sm,
				endMinute: em,
				canBook: canBook,
				ticks: this._buildTicks()
			});
			this._syncUI();
		},

		_barRect: null,
		_activeThumb: null,

		bindBarTouch: function (e) {
			if (!this.data.canBook) return;
			let that = this;
			wx.createSelectorQuery().select('.time-bar').boundingClientRect(function (rect) {
				if (!rect) return;
				that._barRect = rect;
				let x = e.touches[0].clientX - rect.left;
				let minute = (x / rect.width) * TOTAL;
				let ds = Math.abs(minute - that.data.startMinute);
				let de = Math.abs(minute - that.data.endMinute);
				that._activeThumb = ds <= de ? 'start' : 'end';
				that._doMove(e);
			}).exec();
		},

		bindBarMove: function (e) {
			this._doMove(e);
		},

		bindBarEnd: function () {
			this._activeThumb = null;
			this._barRect = null;
		},

		_doMove: function (e) {
			if (!this._barRect || !this._activeThumb) return;
			let x = e.touches[0].clientX - this._barRect.left;
			let raw = (x / this._barRect.width) * TOTAL;
			let m = this._snap(Math.round(raw));
			let sm = this.data.startMinute;
			let em = this.data.endMinute;
			let ss = this.data.slotStartMinute;
			let se = this.data.slotEndMinute;

			if (this._activeThumb === 'start') {
				m = Math.max(ss, Math.min(em - MIN_GAP, m));
				m = this._snap(m);
				if (m < ss) m += SNAP;
				sm = m;
			} else {
				m = Math.max(sm + MIN_GAP, Math.min(se, m));
				m = this._snap(m);
				if (m > se) m -= SNAP;
				em = m;
			}
			if (em - sm < MIN_GAP) return;
			this.setData({ startMinute: sm, endMinute: em });
			this._syncUI();
		},

		onLoad: async function (options) {
			if (!pageHelper.getOptions(this, options)) return;
			if (!pageHelper.getOptions(this, options, 'day')) return;
			if (!pageHelper.getOptions(this, options, 'start')) return;
			if (!pageHelper.getOptions(this, options, 'end')) return;
			if (!pageHelper.getOptions(this, options, 'seatId')) return;
			this.setData({
				seatId: options.seatId,
				day: options.day,
				start: options.start,
				end: options.end,
			});
			this._loadDetail();
		},

		_loadDetail: async function () {
			let id = this.data.id;
			let day = this.data.day;
			let start = this.data.start;
			let end = this.data.end;
			let seatId = this.data.seatId;
			if (!id || !day || !start || !end || !seatId) return;
			let params = { roomId: id, day, start, end, seatId };
			let meet = await cloudHelper.callCloudData('study/detail_for_join_range', params, { title: 'bar' });
			if (!meet) {
				this.setData({ isLoad: null });
				return;
			}
			this.setData({ isLoad: true, meet });
			this._initSlider(meet);
		},

		onPullDownRefresh: async function () {
			await this._loadDetail();
			wx.stopPullDownRefresh();
		},
		url: function (e) { pageHelper.url(e, this); },
		onPageScroll: function (e) { pageHelper.showTopBtn(e, this); },

		bindCheckTap: async function () {
			this.selectComponent("#form-show").checkForms();
		},

		bindSubmitCmpt: async function (e) {
			let forms = e.detail;
			let that = this;
			let callback = async () => {
				try {
					if (that.data.endMinute - that.data.startMinute < MIN_GAP) {
						return pageHelper.showModal('开始与结束最少间隔10分钟');
					}
					let params = {
						roomId: that.data.id,
						day: that.data.day,
						start: that.data.start,
						end: that.data.end,
						seatId: that.data.seatId,
						forms
					};
					await cloudHelper.callCloudSumbit('study/book_range', params, { title: '提交中' }).then(res => {
						wx.showModal({
							title: '温馨提示',
							showCancel: false,
							content: '预约成功！',
							success() {
								wx.reLaunch({
									url: pageHelper.fmtURLByPID('/pages/my/study_detail/my_study_detail?flag=home&id=' + res.data.bookId),
								});
							},
						});
					});
				} catch (err) {
					console.log(err);
				}
			};
			await MeetBiz.subscribeMessageMeet(callback);
		}
	}
});
