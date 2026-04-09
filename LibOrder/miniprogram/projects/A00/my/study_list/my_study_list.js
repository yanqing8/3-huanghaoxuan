const pageHelper = require('../../../../helper/page_helper.js');
const cloudHelper = require('../../../../helper/cloud_helper.js');
const skin = require('../../skin/skin.js');
const PassportBiz = require('../../../../biz/passport_biz.js');

const STATUS_MAP = {
	1: '待到店',
	2: '已核销',
	10: '已取消',
	99: '平台取消',
	20: '已过期',
};

const EMPTY_MAP = {
	0: '暂无预约记录',
	1: '没有待到店的预约',
	2: '没有已完成的记录',
	3: '没有已取消的记录',
};

Page({
	data: {
		allList: [],
		filteredList: [],
		tabIdx: 0,
		emptyText: '暂无预约记录',
	},

	onLoad() {
		wx.setNavigationBarTitle({ title: '我的预约' });
	},

	onReady() {
		PassportBiz.initPage({ skin, that: this, isLoadSkin: true });
	},

	async onShow() {
		try {
			const res = await cloudHelper.callApi('GET', '/api/booking/my-list', {
				page: 1,
				size: 100,
			}, { hint: false });
			const rawList = (res && res.list) ? res.list : [];
			const allList = rawList.map((b) => ({
				...b,
				statusText: b.BOOK_STATUS_DESC || STATUS_MAP[b.BOOK_STATUS] || '未知',
			}));
			this.setData({ allList });
			this._filterList();
		} catch (err) {
			console.warn('[booking/my-list]', err);
			this.setData({ allList: [], filteredList: [] });
		}
	},

	bindTabTap(e) {
		const idx = parseInt(e.currentTarget.dataset.idx, 10);
		this.setData({ tabIdx: idx });
		this._filterList();
	},

	_filterList() {
		const { allList, tabIdx } = this.data;
		let filtered;
		if (tabIdx === 0) {
			filtered = allList;
		} else if (tabIdx === 1) {
			filtered = allList.filter((b) => b.BOOK_STATUS === 1);
		} else if (tabIdx === 2) {
			filtered = allList.filter((b) => b.BOOK_STATUS === 2 || b.BOOK_STATUS === 20);
		} else {
			filtered = allList.filter((b) => b.BOOK_STATUS === 10 || b.BOOK_STATUS === 99);
		}
		this.setData({ filteredList: filtered, emptyText: EMPTY_MAP[tabIdx] });
	},

	bindItemTap(e) {
		const id = e.currentTarget.dataset.id;
		if (!id) return;
		wx.navigateTo({ url: '../study_detail/my_study_detail?id=' + id });
	},

	onPullDownRefresh() {
		this.onShow();
		wx.stopPullDownRefresh();
	},

	url(e) {
		pageHelper.url(e, this);
	},
});
