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
				const svcPics = (setup && setup.SETUP_SERVICE_PIC) || [];
				const offPics = (setup && setup.SETUP_OFFICE_PIC) || [];
				this.setData({
					accountInfo,
					isLoad: true,
					about: {
						SETUP_ADDRESS: (setup && setup.SETUP_ADDRESS) || '',
						SETUP_PHONE: (setup && setup.SETUP_PHONE) || '',
						SETUP_SERVICE_PIC: svcPics.map(setting.fixUrl),
						SETUP_OFFICE_PIC: offPics.map(setting.fixUrl),
					},
				});
			} catch (err) {
				this.setData({
					accountInfo,
					isLoad: true,
					about: {
						SETUP_ADDRESS: '',
						SETUP_PHONE: '',
						SETUP_SERVICE_PIC: [],
						SETUP_OFFICE_PIC: [],
					},
				});
			}
		},
		url: function (e) {
			pageHelper.url(e, this);
		},
	},
});
