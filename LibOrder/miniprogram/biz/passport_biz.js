/**
 * Notes: 注册登录模块业务逻辑
 * Ver : CCMiniCloud Framework 2.0.1 ALL RIGHTS RESERVED BY cclinux@qq.com
 * Date: 2020-11-14 07:48:00 
 */

const BaseBiz = require('./base_biz.js');
const setting = require('../setting/setting.js');

class PassportBiz extends BaseBiz {

	static async initPage({
		skin,
		that,
		isLoadSkin = false,
		tabIndex = -1,
		isModifyNavColor = true
	}) {

		if (isModifyNavColor) {
			wx.setNavigationBarColor({
				backgroundColor: skin.NAV_BG,
				frontColor: skin.NAV_COLOR,
			});
		}

		if (tabIndex > -1) {
			wx.setNavigationBarTitle({
				title: skin.MENU_ITEM[tabIndex]
			});
		}

		skin.IS_SUB = setting.IS_SUB;
		if (isLoadSkin) {
			that.setData({ skin });
		}
	}

}

module.exports = PassportBiz;
module.exports = PassportBiz;
module.exports = PassportBiz;
module.exports = PassportBiz;
module.exports = PassportBiz;