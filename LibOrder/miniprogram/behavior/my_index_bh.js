const pageHelper = require('../helper/page_helper.js');
const cloudHelper = require('../helper/cloud_helper.js');
const setting = require('../setting/setting.js');

module.exports = Behavior({
	data: {
		user: { USER_NAME: '用户' },
		myStudyTodayList: [],
	},

	methods: {
		onLoad: async function () {
			if (setting.IS_SUB) wx.hideHomeButton();
		},

		onShow: async function () {
			try {
				const profile = await cloudHelper.callApi('GET', '/api/user/profile', null, { hint: false });
				if (profile) {
					this.setData({ user: profile });
				}
			} catch (err) {
				console.warn('[user/profile]', err);
			}

			try {
				const list = await cloudHelper.callApi('GET', '/api/booking/today', null, { hint: false });
				const todayList = (list || []).filter((b) => b.BOOK_STATUS === 1);
				this.setData({ myStudyTodayList: todayList });
			} catch (err) {
				console.warn('[booking/today]', err);
				this.setData({ myStudyTodayList: [] });
			}
		},

		onPullDownRefresh: function () {
			this.onShow();
			wx.stopPullDownRefresh();
		},

		onReachBottom: function () {},

		onShareAppMessage: function () {},

		url: function (e) {
			pageHelper.url(e, this);
		},
	},
});
