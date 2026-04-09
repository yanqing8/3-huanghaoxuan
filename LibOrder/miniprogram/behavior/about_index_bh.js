const pageHelper = require('../helper/page_helper.js');
const cloudHelper = require('../helper/cloud_helper.js');
const setting = require('../setting/setting.js');

module.exports = Behavior({
	data: {
		isLoad: false,
	},
	methods: {
		onLoad: async function () {
			const accountInfo = wx.getAccountInfoSync();
			try {
				const setup = await cloudHelper.callApi('GET', '/api/user/setup', null, { hint: false });
				const pics = (setup && setup.SETUP_ABOUT_PIC) || [];
				this.setData({
					accountInfo,
					isLoad: true,
					about: {
						SETUP_ABOUT: (setup && setup.SETUP_ABOUT) || '自习室预约平台',
						SETUP_ABOUT_PIC: pics.map(setting.fixUrl),
					},
				});
			} catch (err) {
				this.setData({
					accountInfo,
					isLoad: true,
					about: {
						SETUP_ABOUT: '自习室预约平台',
						SETUP_ABOUT_PIC: [],
					},
				});
			}
		},
		url: function (e) {
			pageHelper.url(e, this);
		},
	},
});
