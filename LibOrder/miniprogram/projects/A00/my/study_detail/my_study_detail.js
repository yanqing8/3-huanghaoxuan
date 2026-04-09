let behavior = require('../../../../behavior/my_study_detail_bh.js');
let PassortBiz = require('../../../../biz/passport_biz.js');
let skin = require('../../skin/skin.js');

Page({
	behaviors: [behavior],
	onReady: function () {
		PassortBiz.initPage({ skin, that: this, isLoadSkin: true });
		wx.setNavigationBarTitle({ title: '自习预约详情' });
	},
});
