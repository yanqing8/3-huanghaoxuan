const setting = require('./setting/setting.js');
const authHelper = require('./helper/auth_helper.js');

App({
	onLaunch: function (options) {
		if (setting.API_BASE_URL) {
			authHelper.ensureSilentLogin().catch(function (e) {
				console.warn('预取静默登录失败', e);
			});
		}

		this.globalData = {};

		wx.getSystemInfo({
			success: e => {
				this.globalData.statusBar = e.statusBarHeight;
				let capsule = wx.getMenuButtonBoundingClientRect();
				if (capsule) {
					this.globalData.custom = capsule;
					this.globalData.customBar = capsule.bottom + capsule.top - e.statusBarHeight;
				} else {
					this.globalData.customBar = e.statusBarHeight + 50;
				}
			}
		});
	},
})
