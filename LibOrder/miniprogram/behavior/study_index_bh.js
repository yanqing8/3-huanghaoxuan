const pageHelper = require('../helper/page_helper.js');

module.exports = Behavior({
	data: {},
	methods: {
		onLoad: async function () {
			this.setData({
				_params: { typeId: 0 },
			});
		},
		onShow: async function () {},
		url: async function (e) {
			pageHelper.url(e, this);
		},
		bindCommListCmpt: function (e) {
			pageHelper.commListListener(this, e);
		},
		onShareAppMessage: function () {},
		_setNavTitle: function () {
			wx.setNavigationBarTitle({ title: '自习室座位' });
		},
	},
});
