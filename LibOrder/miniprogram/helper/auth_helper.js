/**
 * 静默登录：wx.login / dev-login 换 JWT，写入 CACHE_TOKEN；全站请求前调用
 */
const cacheHelper = require('./cache_helper.js');
const constants = require('../biz/constants.js');
const setting = require('../setting/setting.js');

let inFlight = null;

function ensureSilentLogin() {
	const user = cacheHelper.get(constants.CACHE_TOKEN);
	if (user && user.id) {
		return Promise.resolve();
	}
	if (inFlight) {
		return inFlight;
	}
	const base = (setting.API_BASE_URL || '').replace(/\/$/, '');
	if (!base) {
		return Promise.reject({ code: 500, msg: 'API_BASE_URL 未配置' });
	}
	inFlight = new Promise(function (resolve, reject) {
		const finish = function (token) {
			cacheHelper.set(constants.CACHE_TOKEN, { id: token }, 86400 * 14);
			resolve();
		};
		const fail = function (err) {
			reject(err || { msg: '静默登录失败' });
		};
		/** 后端已配微信时必须走 code2session */
		function wxSilentLogin() {
			wx.login({
				success: function (loginRes) {
					if (!loginRes.code) {
						fail({ msg: 'wx.login 未返回 code' });
						return;
					}
					wx.request({
						url: base + '/api/auth/wx-login',
						method: 'POST',
						timeout: 25000,
						header: { 'Content-Type': 'application/json' },
						data: { code: loginRes.code },
						success: function (res) {
							if (res.data && res.data.code === 200 && res.data.data && res.data.data.token) {
								finish(res.data.data.token);
							} else {
								fail(res.data);
							}
						},
						fail: function (err) {
							console.error('[auth] /api/auth/wx-login', err && err.errMsg, err);
							fail(err);
						}
					});
				},
				fail: function (err) {
					console.error('[auth] wx.login', err && err.errMsg, err);
					fail(err);
				}
			});
		}
		if (setting.USE_DEV_LOGIN) {
			wx.request({
				url: base + '/api/auth/dev-login',
				method: 'POST',
				timeout: 15000,
				header: { 'Content-Type': 'application/json' },
				data: { openId: setting.DEV_OPEN_ID || 'dev-openid-1' },
				success: function (res) {
					var d = res.data;
					if (d && d.code === 200 && d.data && d.data.token) {
						finish(d.data.token);
						return;
					}
					var msg = (d && d.msg) ? d.msg : '';
					if (msg.indexOf('wx-login') >= 0 || msg.indexOf('已配置微信') >= 0) {
						wxSilentLogin();
						return;
					}
					fail(d || { msg: 'dev-login 失败' });
				},
				fail: function (err) {
					console.error('[auth] /api/auth/dev-login', err && err.errMsg, err);
					fail(err);
				}
			});
			return;
		}
		wxSilentLogin();
	});
	inFlight = inFlight.then(
		function (v) {
			inFlight = null;
			return v;
		},
		function (e) {
			inFlight = null;
			throw e;
		}
	);
	return inFlight;
}

/** 清除本地 token，用于 JWT 过期后强制重新静默登录 */
function clearUserToken() {
	cacheHelper.remove(constants.CACHE_TOKEN);
}

module.exports = {
	ensureSilentLogin,
	clearUserToken
};
