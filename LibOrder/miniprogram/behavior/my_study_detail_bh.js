const pageHelper = require('../helper/page_helper.js');
const cloudHelper = require('../helper/cloud_helper.js');
const timeHelper = require('../helper/time_helper.js');
const qrcodeLib = require('../lib/tools/qrcode_lib.js');
const MeetBiz = require('../biz/meet_biz.js');

module.exports = Behavior({
	data: {
		isLoad: false,
		isShowHome: false,
	},
	methods: {
		onLoad: function (options) {
			if (!pageHelper.getOptions(this, options)) return;
			if (options && options.flag == 'home') {
				this.setData({ isShowHome: true });
			}
			this._loadDetail();
		},

		_loadDetail: async function () {
			const id = this.data.id;
			if (!id) return;
			try {
				const join = await cloudHelper.callApi('GET', '/api/booking/' + id, null, { hint: false });
				if (join) {
					const qrImageData = qrcodeLib.drawImg('study=' + join.BOOK_CODE, {
						typeNumber: 1,
						errorCorrectLevel: 'L',
						size: 100,
					});
					this.setData({ isLoad: true, join, qrImageData });
				}
			} catch (err) {
				console.warn('[booking/detail]', err);
			}
		},

		onPullDownRefresh: function () {
			this._loadDetail();
			wx.stopPullDownRefresh();
		},

		bindCancelTap: async function () {
			const that = this;
			pageHelper.showConfirm('确定要取消该预约吗？', async () => {
				try {
					await cloudHelper.callApi('POST', '/api/booking/' + that.data.id + '/cancel', {}, { title: '取消中...' });
					pageHelper.showNoneToast('已取消');
					that._loadDetail();
				} catch (err) {
					console.warn('[booking/cancel]', err);
				}
			});
		},

		url: function (e) {
			pageHelper.url(e, this);
		},

		bindCalendarTap: function () {
			let join = this.data.join;
			let title = join.BOOK_ROOM_TITLE + ' ' + join.BOOK_SEAT_LABEL;
			let day = join.BOOK_DAY;
			if (day && day.indexOf('月') > 0) {
				return pageHelper.showModal('无法解析日期，请稍后在列表中重试');
			}
			let startTime = timeHelper.time2Timestamp(day + ' ' + join.BOOK_TIME_START + ':00') / 1000;
			let endTime = timeHelper.time2Timestamp(day + ' ' + join.BOOK_TIME_END + ':00') / 1000;
			MeetBiz.addMeetPhoneCalendar(title, startTime, endTime);
		},
	},
});
