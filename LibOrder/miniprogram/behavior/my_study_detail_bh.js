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
			this._loadDetail();
			if (options && options.flag == 'home') {
				this.setData({ isShowHome: true });
			}
		},
		_loadDetail: async function () {
			let id = this.data.id;
			if (!id) return;
			let opts = { title: 'bar' };
			try {
				let join = await cloudHelper.callCloudData('study/my_detail', { id }, opts);
				if (!join) {
					this.setData({ isLoad: null });
					return;
				}
				let qrImageData = qrcodeLib.drawImg('study=' + join.BOOK_CODE, {
					typeNumber: 1,
					errorCorrectLevel: 'L',
					size: 100,
				});
				this.setData({ isLoad: true, join, qrImageData });
			} catch (err) {
				console.error(err);
			}
		},
		onPullDownRefresh: async function () {
			await this._loadDetail();
			wx.stopPullDownRefresh();
		},
		bindCancelTap: async function () {
			let callback = async () => {
				try {
					let opts = { title: '取消中' };
					await cloudHelper.callCloudSumbit('study/my_cancel', { bookId: this.data.id }, opts).then(() => {
						let join = this.data.join;
						join.BOOK_STATUS = 10;
						this.setData({ join });
						pageHelper.showNoneToast('已取消');
					});
				} catch (err) {
					console.log(err);
				}
			};
			pageHelper.showConfirm('确认取消该座位预约?', callback);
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
