const pageHelper = require('../helper/page_helper.js');
const cloudHelper = require('../helper/cloud_helper.js');

module.exports = Behavior({
	data: {},
	methods: {
		onLoad: function () {},
		onShow: function () {},
		url: async function (e) {
			pageHelper.url(e, this);
		},
		bindCommListCmpt: function (e) {
			pageHelper.commListListener(this, e);
		},
		getSearchMenu: function (skin, that) {
			wx.setNavigationBarTitle({ title: '我的自习座位' });
			let sortItem1 = [
				{ label: '排序', type: '', value: '' },
				{ label: '按时间倒序', type: 'timedesc', value: '' },
				{ label: '按时间正序', type: 'timeasc', value: '' },
			];
			let sortMenus = [
				{ label: '全部', type: '', value: '' },
				{ label: '今日', type: 'today', value: '' },
				{ label: '明日', type: 'tomorrow', value: '' },
				{ label: '已预约', type: 'succ', value: '' },
				{ label: '已取消', type: 'cancel', value: '' },
			];
			that.setData({ sortItems: [sortItem1], sortMenus });
		},
		bindCancelTap: async function (e) {
			let callback = async () => {
				let bookId = pageHelper.dataset(e, 'id');
				try {
					let opts = { title: '取消中' };
					await cloudHelper.callCloudSumbit('study/my_cancel', { bookId }, opts).then(() => {
						pageHelper.modifyListNode(bookId, this.data.dataList.list, 'BOOK_STATUS', 10, '_id');
						this.setData({ dataList: this.data.dataList });
						pageHelper.showNoneToast('已取消');
					});
				} catch (err) {
					console.log(err);
				}
			};
			pageHelper.showConfirm('确认取消该座位预约?', callback);
		},
	},
});
