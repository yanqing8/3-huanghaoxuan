const pageHelper = require('../helper/page_helper.js');
const cloudHelper = require('../helper/cloud_helper.js');
const validate = require('../helper/validate.js');

module.exports = Behavior({
	data: {
		isLoad: false,
	},
	methods: {
		onLoad: async function () {
			await this._loadDetail();
		},

		_loadDetail: async function () {
			try {
				const user = await cloudHelper.callApi('GET', '/api/user/profile', null, { hint: false });
				if (!user) {
					this.setData({
						isLoad: true,
						formName: '',
						formMobile: '',
					});
					wx.setNavigationBarTitle({ title: '注册' });
					return;
				}
				this.setData({
					isLoad: true,
					formName: user.USER_NAME,
					formMobile: user.USER_MOBILE,
				});
			} catch (err) {
				console.warn('[user/profile]', err);
				this.setData({ isLoad: true });
			}
		},

		onReady: function () {},
		onShow: function () {},

		onPullDownRefresh: async function () {
			await this._loadDetail();
			wx.stopPullDownRefresh();
		},

		bindGetPhoneNumber: async function (e) {
			if (e.detail.errMsg === 'getPhoneNumber:ok') {
				const cloudID = e.detail.cloudID;
				try {
					const phone = await cloudHelper.callApi('POST', '/api/user/phone', { cloudID }, { title: '手机验证中' });
					if (!phone || phone.length < 11) {
						wx.showToast({ title: '手机号码获取失败，请重新填写', icon: 'none', duration: 2000 });
					} else {
						this.setData({ formMobile: phone });
					}
				} catch (err) {
					wx.showToast({ title: '手机号码获取失败', icon: 'none' });
				}
			} else {
				wx.showToast({ title: '手机号码获取失败，请重新填写', icon: 'none' });
			}
		},

		bindSubmitTap: async function () {
			try {
				let data = this.data;
				let mobile = data.formMobile;
				if (mobile.length !== 11) return pageHelper.showModal('请填写正确的手机号码');

				let CHECK_FORM = {
					name: 'formName|must|string|min:1|max:20|name=姓名',
					mobile: 'formMobile|must|len:11|name=手机',
				};
				data = validate.check(data, CHECK_FORM, this);
				if (!data) return;

				await cloudHelper.callApi('POST', '/api/user/edit', data, { title: '提交中' });
				pageHelper.showSuccToast('提交成功', 1500, () => {
					wx.navigateBack();
				});
			} catch (err) {
				console.error(err);
			}
		},
	},
});
