const pageHelper = require('../helper/page_helper.js');
const cloudHelper = require('../helper/cloud_helper.js');

const TOTAL = 1440;
const MIN_GAP = 10;
const SNAP = 5;

function _fmtDate(d) {
	const y = d.getFullYear();
	const m = String(d.getMonth() + 1).padStart(2, '0');
	const dd = String(d.getDate()).padStart(2, '0');
	return y + '-' + m + '-' + dd;
}

function _nowMinute() {
	const d = new Date();
	return d.getHours() * 60 + d.getMinutes();
}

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
		effectiveStartMinute: 0,
		canBook: true,
		greenLeftPct: 0,
		greenWidthPct: 100,
		yellowLeftPct: 0,
		yellowWidthPct: 0,
		startPct: 0,
		endPct: 100,
		ticks: [],
		meet: {},
		expiredTip: '',
		bookedBlocks: [],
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
			let effStart = this.data.effectiveStartMinute;
			let se = this.data.slotEndMinute;
			this.setData({
				start: this._m2t(sm),
				end: this._m2t(em),
				greenLeftPct: (effStart / TOTAL) * 100,
				greenWidthPct: ((se - effStart) / TOTAL) * 100,
				yellowLeftPct: (sm / TOTAL) * 100,
				yellowWidthPct: ((em - sm) / TOTAL) * 100,
				startPct: (sm / TOTAL) * 100,
				endPct: (em / TOTAL) * 100,
			});
		},

		_parseBookedRanges: function (meet) {
			let that = this;
			let raw = meet.bookedRanges || [];
			console.log('[join] bookedRanges from API:', JSON.stringify(raw));
			let ranges = raw.map(function (r) {
				return { s: that._t2m(r.start), e: that._t2m(r.end) };
			});
			ranges.sort(function (a, b) { return a.s - b.s; });
			return ranges;
		},

		_buildBookedBlocks: function (ranges) {
			return ranges.map(function (r, i) {
				return {
					idx: i,
					leftPct: (r.s / TOTAL) * 100,
					widthPct: ((r.e - r.s) / TOTAL) * 100,
				};
			});
		},

		_overlapsBooked: function (sm, em) {
			let ranges = this._bookedRangesArr || [];
			for (let i = 0; i < ranges.length; i++) {
				if (sm < ranges[i].e && em > ranges[i].s) return true;
			}
			return false;
		},

		/** 构建所有可约空闲区间 */
		_buildFreeGaps: function () {
			let effStart = this.data.effectiveStartMinute;
			let se = this.data.slotEndMinute;
			let ranges = (this._bookedRangesArr || []).slice().sort(function (a, b) { return a.s - b.s; });
			let gaps = [];
			let cursor = effStart;
			for (let i = 0; i < ranges.length; i++) {
				if (ranges[i].s > cursor) {
					gaps.push({ s: cursor, e: Math.min(ranges[i].s, se) });
				}
				cursor = Math.max(cursor, ranges[i].e);
			}
			if (cursor < se) {
				gaps.push({ s: cursor, e: se });
			}
			return gaps;
		},

		/** 找到 minute 所在的空闲区间，没有则返回 null */
		_findGapAt: function (minute) {
			let gaps = this._buildFreeGaps();
			for (let i = 0; i < gaps.length; i++) {
				if (minute >= gaps[i].s && minute < gaps[i].e) return gaps[i];
			}
			return null;
		},

		_findFirstFreeGap: function (effStart, se, ranges) {
			let sorted = ranges.slice().sort(function (a, b) { return a.s - b.s; });
			let cursor = effStart;
			for (let i = 0; i < sorted.length; i++) {
				let r = sorted[i];
				if (r.s <= cursor) {
					cursor = Math.max(cursor, r.e);
					continue;
				}
				let gapEnd = Math.min(r.s, se);
				if (gapEnd - cursor >= MIN_GAP) {
					return { s: cursor, e: Math.min(cursor + MIN_GAP, gapEnd) };
				}
				cursor = Math.max(cursor, r.e);
			}
			if (se - cursor >= MIN_GAP) {
				return { s: cursor, e: cursor + MIN_GAP };
			}
			return null;
		},

		_initSlider: function (meet) {
			let ss = this._t2m(meet.slotStart || this.data.start);
			let se = this._t2m(meet.slotEnd || this.data.end);
			if (se <= ss) se = ss;

			let effStart = ss;
			let expiredTip = '';
			let isToday = this.data.day === _fmtDate(new Date());
			if (isToday) {
				let now = _nowMinute();
				let nowSnapped = this._snap(Math.ceil(now / SNAP) * SNAP);
				if (nowSnapped > ss) {
					effStart = nowSnapped;
					expiredTip = this._m2t(ss) + '~' + this._m2t(effStart) + ' 已过期';
				}
			}

			let bookedRanges = this._parseBookedRanges(meet);
			let bookedBlocks = this._buildBookedBlocks(bookedRanges);
			console.log('[join] bookedRanges:', JSON.stringify(bookedRanges), 'bookedBlocks:', JSON.stringify(bookedBlocks));

			let gap = this._findFirstFreeGap(effStart, se, bookedRanges);
			let canBook = !!gap;
			let sm, em;
			if (gap) {
				sm = this._snap(gap.s);
				em = this._snap(gap.e);
				if (em - sm < MIN_GAP) em = sm + MIN_GAP;
				if (em > se) canBook = false;
			} else {
				sm = effStart;
				em = effStart + MIN_GAP;
				canBook = false;
			}

			this._bookedRangesArr = bookedRanges;

			this.setData({
				slotStartMinute: ss,
				slotEndMinute: se,
				effectiveStartMinute: effStart,
				startMinute: sm,
				endMinute: em,
				canBook: canBook,
				expiredTip: expiredTip,
				ticks: this._buildTicks(),
				bookedBlocks: bookedBlocks,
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

				// 判断点击位置是否在另一个空闲区间
				let curGap = that._findGapAt(that.data.startMinute);
				let tapGap = that._findGapAt(minute);
				if (tapGap && (!curGap || tapGap.s !== curGap.s || tapGap.e !== curGap.e)) {
					// 点击了不同的空闲区间，两个滑块一起跳过去
					let sm = that._snap(Math.max(tapGap.s, Math.floor(minute / SNAP) * SNAP));
					if (sm < tapGap.s) sm += SNAP;
					let em = sm + MIN_GAP;
					if (em > tapGap.e) {
						em = that._snap(tapGap.e);
						sm = em - MIN_GAP;
						if (sm < tapGap.s) sm = that._snap(tapGap.s);
					}
					that.setData({ startMinute: sm, endMinute: em });
					that._syncUI();
					that._activeThumb = 'end';
					return;
				}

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
			let effStart = this.data.effectiveStartMinute;
			let se = this.data.slotEndMinute;

			if (this._activeThumb === 'start') {
				m = Math.max(effStart, Math.min(em - MIN_GAP, m));
				m = this._snap(m);
				if (m < effStart) m += SNAP;
				sm = m;
			} else {
				m = Math.max(sm + MIN_GAP, Math.min(se, m));
				m = this._snap(m);
				if (m > se) m -= SNAP;
				em = m;
			}
			if (em - sm < MIN_GAP) return;
			if (this._overlapsBooked(sm, em)) return;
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
			try {
				const meet = await cloudHelper.callApi('POST', '/api/study/detail-for-join', {
					roomId: id, day, start, end, seatId
				}, { hint: false });
				if (meet) {
					this.setData({ isLoad: true, meet });
					this._initSlider(meet);
				}
			} catch (err) {
				console.warn('[detail-for-join]', err);
			}
		},

		onPullDownRefresh: function () {
			this._loadDetail();
			wx.stopPullDownRefresh();
		},
		url: function (e) { pageHelper.url(e, this); },
		onPageScroll: function (e) { pageHelper.showTopBtn(e, this); },

		bindSubmitDirect: async function () {
			let that = this;
			if (that.data.endMinute - that.data.startMinute < MIN_GAP) {
				return pageHelper.showModal('开始与结束最少间隔10分钟');
			}
			const start = that._m2t(that.data.startMinute);
			const end = that._m2t(that.data.endMinute);

			try {
				const res = await cloudHelper.callApi('POST', '/api/study/book', {
					roomId: that.data.id,
					day: that.data.day,
					start: start,
					end: end,
					seatId: that.data.seatId,
					forms: [],
				}, { title: '提交中...', hint: false });
				if (res && res.result === 'ok') {
					wx.showModal({
						title: '预约成功',
						content: '请按时到店签到',
						showCancel: false,
						success() {
							wx.redirectTo({ url: '/projects/A00/my/study_list/my_study_list' });
						},
					});
				}
			} catch (err) {
				const msg = (err && err.msg) || String(err);
				if (msg.indexOf('手机号') > -1 || msg.indexOf('个人信息') > -1) {
					wx.showModal({
						title: '提示',
						content: '请先完善个人信息（手机号必填），再进行预约',
						confirmText: '去填写',
						success(res) {
							if (res.confirm) {
								wx.navigateTo({ url: '/projects/A00/my/edit/my_edit' });
							}
						}
					});
				} else {
					pageHelper.showModal(msg);
				}
			}
		}
	}
});
