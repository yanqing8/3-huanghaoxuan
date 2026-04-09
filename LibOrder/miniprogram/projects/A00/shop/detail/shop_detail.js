const pageHelper = require('../../../../helper/page_helper.js');
const cloudHelper = require('../../../../helper/cloud_helper.js');
const setting = require('../../../../setting/setting.js');
const skin = require('../../skin/skin.js');
const PassportBiz = require('../../../../biz/passport_biz.js');

Page({
	data: {
		skin,
		shop: null,
	},

	onLoad(options) {
		const id = options.id;
		if (!id) return;
		this._loadShop(id);
	},

	onReady() {
		PassportBiz.initPage({ skin, that: this, isLoadSkin: true, tabIndex: -1, isModifyNavColor: true });
	},

	async _loadShop(id) {
		try {
			const shop = await cloudHelper.callApi('GET', '/api/shop/' + id, null, { hint: false });
			if (shop) {
				shop.cover = setting.fixUrl(shop.cover);
				this.setData({ shop });
			} else {
				pageHelper.showModal('店铺不存在或已下架');
			}
		} catch (err) {
			console.warn('[shop/view]', err);
		}
	},

	bindCallPhone() {
		const s = this.data.shop;
		if (!s || !s.phone) return;
		wx.makePhoneCall({ phoneNumber: s.phone });
	},

	bindRoomTap(e) {
		const shop = this.data.shop;
		if (shop && !shop.open) {
			wx.showToast({ title: '店铺暂停营业', icon: 'none' });
			return;
		}
		const id = e.currentTarget.dataset.id;
		if (!id) return;
		wx.navigateTo({ url: '../../study/detail/study_detail?id=' + encodeURIComponent(id) });
	},

	onPullDownRefresh() {
		const shop = this.data.shop;
		if (shop && shop.id) {
			this._loadShop(shop.id);
		}
		wx.stopPullDownRefresh();
	},

	url(e) {
		pageHelper.url(e, this);
	},
});
