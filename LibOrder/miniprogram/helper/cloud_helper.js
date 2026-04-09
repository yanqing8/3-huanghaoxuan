 /**
  * Notes: 云操作类库
  * Ver : CCMiniCloud Framework 2.0.1 ALL RIGHTS RESERVED BY cclinux@qq.com
  * Date: 2023-11-14 07:48:00 
  */

 const helper = require('./helper.js');
 const dataHelper = require('./data_helper.js');
 const cacheHelper = require('./cache_helper.js');
 const constants = require('../biz/constants.js');
 const setting = require('../setting/setting.js');
 const contentCheckHelper = require('../helper/content_check_helper.js');
 const pageHelper = require('../helper/page_helper.js');
 const authHelper = require('./auth_helper.js');

 const CODE = {
 	SUCC: 200,
 	SVR: 500, //服务器错误  
 	LOGIC: 1600, //逻辑错误 
 	DATA: 1301, // 数据校验错误 
 	HEADER: 1302, // header 校验错误  

 	ADMIN_ERROR: 2401 //管理员错误
 };

 // 云函数提交请求(直接异步，无提示)
 function callCloudSumbitAsync(route, params = {}, options) {
 	if (!helper.isDefined(options)) options = {
 		hint: false
 	}
 	if (!helper.isDefined(options.hint)) options.hint = false;
 	return callCloud(route, params, options)
 }

 // 云函数提交请求(异步)
 async function callCloudSumbit(route, params = {}, options) {
 	if (!helper.isDefined(options)) options = {
 		title: '提交中..'
 	}
 	if (!helper.isDefined(options.title)) options.title = '提交中..';
 	return await callCloud(route, params, options);
 }

 // 云函数获取数据请求(异步)
 async function callCloudData(route, params = {}, options) {
 	if (!helper.isDefined(options)) options = {
 		title: '加载中..'
 	}

 	if (!helper.isDefined(options.title)) options.title = '加载中..';
 	let result = await callCloud(route, params, options).catch(err => {
 		return null; // 异常情况下返回空数据
 	});

 	// 直接提取数据 返回值有[], {} 两种形式，如果为空{} ,返回 null
 	if (result && helper.isDefined(result.data)) {
 		result = result.data;
 		if (Array.isArray(result)) {
 			// 数组处理
 		} else if (Object.keys(result).length == 0) {
 			result = null; //对象处理
 		}

 	}
 	return result;
 }

 function getInvokeToken(route) {
 	let token = '';
 	if (route.indexOf('admin/') > -1) {
 		let admin = cacheHelper.get(constants.CACHE_ADMIN);
 		if (admin && admin.token) token = admin.token;
 	} else {
 		let user = cacheHelper.get(constants.CACHE_TOKEN);
 		if (user && user.id) token = user.id;
 	}
 	return token;
 }

 // 云函数请求(异步)；用户路由先发静默登录再带 token 调用
 function callCloud(route, params = {}, options) {

 	let title = '加载中';
 	let hint = true; //数据请求时是否mask提示 

 	// 标题
 	if (helper.isDefined(options) && helper.isDefined(options.title))
 		title = options.title;

 	// 是否给提示
 	if (helper.isDefined(options) && helper.isDefined(options.hint))
 		hint = options.hint;

 	// 是否输出错误并处理
 	if (helper.isDefined(options) && helper.isDefined(options.doFail))
 		doFail = options.doFail;

 	if (hint) {
 		if (title == 'bar')
 			wx.showNavigationBarLoading();
 		else
 			wx.showLoading({
 				title: title,
 				mask: true
 			})
 	}

 	const base = setting.API_BASE_URL || '';
 	if (!base) {
 		if (hint) {
 			if (title == 'bar')
 				wx.hideNavigationBarLoading();
 			else
 				wx.hideLoading();
 			wx.showModal({
 				title: '配置错误',
 				content: '请在 setting.js 中配置 API_BASE_URL',
 				showCancel: false
 			});
 		}
 		return Promise.reject({ code: CODE.SVR, msg: 'API_BASE_URL 未配置' });
 	}

 	const baseUrl = base.replace(/\/$/, '');
 	const isAdminRoute = route.indexOf('admin/') > -1;

 	function hideHintLoad() {
 		if (hint) {
 			if (title == 'bar')
 				wx.hideNavigationBarLoading();
 			else
 				wx.hideLoading();
 		}
 	}

 	return new Promise(function (resolve, reject) {
 		let PID = pageHelper.getPID();

 		function sendInvoke(attempt) {
 			let token = getInvokeToken(route);
 			let skipHideOnComplete = false;
 			wx.request({
 				url: baseUrl + '/api/cloud/invoke',
 				method: 'POST',
 				timeout: 60000,
 				header: { 'Content-Type': 'application/json' },
 				data: {
 					route: route,
 					token,
 					PID,
 					params
 				},
 				success: function (res) {
 					const result = res.data;
 					if (!result || typeof result.code === 'undefined') {
 						if (hint) {
 							wx.showModal({
 								title: '温馨提示',
 								content: '服务器返回异常',
 								showCancel: false
 							});
 						}
 						reject(result || {});
 						return;
 					}
 					if (result.code == CODE.LOGIC || result.code == CODE.DATA) {
 						var needRelogin = !isAdminRoute && attempt < 1 && result.msg && (
 							result.msg.indexOf('请先登录') >= 0 || result.msg.indexOf('登录') >= 0
 						);
 						if (needRelogin) {
 							skipHideOnComplete = true;
 							authHelper.clearUserToken();
 							authHelper.ensureSilentLogin().then(function () {
 								sendInvoke(attempt + 1);
 							}).catch(function (e) {
 								hideHintLoad();
 								if (hint) {
 									wx.showModal({
 										title: '温馨提示',
 										content: (e && e.msg) ? e.msg : '登录失败，请稍后重试',
 										showCancel: false
 									});
 								}
 								reject(e || {});
 							});
 							return;
 						}
 						if (hint) {
 							wx.showModal({
 								title: '温馨提示',
 								content: result.msg,
 								showCancel: false
 							});
 						}
 						reject(result);
 						return;
					} else if (result.code == CODE.ADMIN_ERROR) {
						wx.reLaunch({
							url: '/projects/A00/default/index/default_index',
						});
						return;
 					} else if (result.code != CODE.SUCC) {
 						if (hint) {
 							wx.showModal({
 								title: '温馨提示',
 								content: result.msg || '系统开小差了，请稍后重试',
 								showCancel: false
 							});
 						}
 						reject(result);
 						return;
 					}
 					resolve(result);
 				},
 				fail: function (err) {
 					console.error('[cloud]', route, err && err.errMsg, err);
 					if (hint) {
 						var tip = '网络故障，请检查 API_BASE_URL 与服务器是否可达';
 						if (err && err.errMsg && err.errMsg.indexOf('timeout') >= 0) {
 							tip = '请求超时（可能是本机后端未启动、IP/端口不通，或静默登录时后端访问微信较慢）';
 						}
 						wx.showModal({
 							title: '',
 							content: tip,
 							showCancel: false
 						});
 					}
 					reject(err || {});
 				},
 				complete: function () {
 					if (hint && !skipHideOnComplete) {
 						if (title == 'bar')
 							wx.hideNavigationBarLoading();
 						else
 							wx.hideLoading();
 					}
 				}
 			});
 		}

 		if (isAdminRoute) {
 			sendInvoke(0);
 		} else {
 			authHelper.ensureSilentLogin().then(function () {
 				sendInvoke(0);
 			}).catch(function (e) {
 				hideHintLoad();
 				if (hint) {
 					wx.showModal({
 						title: '温馨提示',
 						content: (e && e.msg) ? e.msg : '静默登录失败，请检查网络与后端配置',
 						showCancel: false
 					});
 				}
 				reject(e || {});
 			});
 		}
 	});
 }

 /**
  * 数据列表请求
  * @param {*} that 
  * @param {*} listName 
  * @param {*} route 
  * @param {*} params 
  * @param {*} options 
  * @param {*} isReverse  是否倒序
  */
 async function dataList(that, listName, route, params, options, isReverse = false) {

 	console.log('dataList begin');

 	if (!helper.isDefined(that.data[listName]) || !that.data[listName]) {
 		let data = {};
 		data[listName] = {
 			page: 1,
 			size: 20,
 			list: [],
 			count: 0,
 			total: 0,
 			oldTotal: 0
 		};
 		that.setData(data);
 	}

 	//改为后台默认控制
 	//if (!helper.isDefined(params.size))
 	//	params.size = 20;

 	if (!helper.isDefined(params.isTotal))
 		params.isTotal = true;

 	let page = params.page;
 	let count = that.data[listName].count;
 	if (page > 1 && page > count) {
 		wx.showToast({
 			duration: 500,
 			icon: 'none',
 			title: '没有更多数据了',
 		});
 		return;
 	}

 	// 删除未赋值的属性
 	for (let k in params) {
 		if (!helper.isDefined(params[k]))
 			delete params[k];
 	}

 	// 记录当前老的总数
 	let oldTotal = 0;
 	if (that.data[listName] && that.data[listName].total)
 		oldTotal = that.data[listName].total;
 	params.oldTotal = oldTotal;

 	// 云函数调用 
 	await callCloud(route, params, options).then(function (res) {
 		console.log('cloud begin');

 		// 数据合并
 		let dataList = res.data;
 		let tList = that.data[listName].list;

 		if (dataList.page == 1) {
 			tList = res.data.list;
 		} else if (dataList.page > that.data[listName].page) { //大于当前页才能更新
 			if (isReverse)
 				tList = res.data.list.concat(tList);
 			else
 				tList = tList.concat(res.data.list);
 		} else
 			return;

 		dataList.list = tList;
 		let listData = {};
 		listData[listName] = dataList;

 		that.setData(listData);

 		console.log('cloud END');
 	}).catch(err => {
 		console.log(err)
 	});

 	console.log('dataList END');

 }

 /**
  * 图片上传到云空间
  * @param {*} imgList 
  * @param {*} dir 
  * @param {*} id 
  */
 async function transTempPics(imgList, dir, id) {
 	const base = (setting.API_BASE_URL || '').replace(/\/$/, '');
 	for (let i = 0; i < imgList.length; i++) {
 		let filePath = imgList[i];
 		let m = filePath.match(/\.[^.]+?$/);
 		let ext = m ? m[0] : '.jpg';
 		if (filePath.includes('tmp') || filePath.includes('temp') || filePath.includes('wxfile')) {
 			let sub = id ? (dir + id + '/') : dir;
 			let url = base + '/api/upload?subdir=' + encodeURIComponent(sub.replace(/^\//, ''));
 			await new Promise(function (resolve) {
 				wx.uploadFile({
 					url: url,
 					filePath: filePath,
 					name: 'file',
 					success: function (up) {
 						try {
 							let data = JSON.parse(up.data);
 							imgList[i] = data.url || data.fileID || imgList[i];
 						} catch (e) {
 							console.error(e);
 						}
 						resolve();
 					},
 					fail: function (e) {
 						console.error(e);
 						resolve();
 					}
 				});
 			});
 		}
 	}
 	return imgList;
 }

 /**
  * 单个图片上传到云空间
  * @param {*} img 
  * @param {*} dir 
  * @param {*} id 
  * @return 返回cloudId
  */
 async function transTempPicOne(img, dir, id, isCheck = true) {

 	if (isCheck) {
 		wx.showLoading({
 			title: '图片校验中',
 			mask: true
 		});
 		let check = await contentCheckHelper.imgCheck(img);
 		if (!check) {
 			wx.hideLoading();
 			return pageHelper.showModal('不合适的图片, 请重新上传', '温馨提示');
 		}
 		wx.hideLoading();
 	}



 	let imgList = [img];
 	imgList = await transTempPics(imgList, dir, id);

 	if (imgList.length == 0)
 		return '';
 	else {
 		return imgList[0];
 	}


 }

 /**
  * RESTful API 调用（替代 callCloudData/callCloudSumbit）
  * @param {string} method  'GET' | 'POST'
  * @param {string} path    如 '/api/shop/list'
  * @param {object} data    GET 时拼 querystring，POST 时作 body
  * @param {object} options { title:'加载中', hint:true }
  */
 async function callApi(method, path, data, options) {
 	if (!options) options = {};
 	const base = (setting.API_BASE_URL || '').replace(/\/$/, '');
 	if (!base) throw { code: 500, msg: 'API_BASE_URL 未配置' };

 	await authHelper.ensureSilentLogin();
 	const cached = cacheHelper.get(constants.CACHE_TOKEN);
 	const token = cached ? cached.id : '';

 	if (options.title) wx.showLoading({ title: options.title, mask: true });

 	let url = base + path;
 	if (method === 'GET' && data && Object.keys(data).length > 0) {
 		const qs = Object.entries(data)
 			.filter(([, v]) => v !== null && v !== undefined && v !== '')
 			.map(([k, v]) => encodeURIComponent(k) + '=' + encodeURIComponent(v))
 			.join('&');
 		if (qs) url += '?' + qs;
 	}

 	return new Promise((resolve, reject) => {
 		wx.request({
 			url,
 			method,
 			timeout: 30000,
 			header: {
 				'Content-Type': 'application/json',
 				'Authorization': 'Bearer ' + token
 			},
 			data: method === 'GET' ? undefined : (data || {}),
 			success(res) {
 				if (options.title) wx.hideLoading();
 				const d = res.data;
 				if (d && d.code === CODE.SUCC) {
 					resolve(d.data);
 				} else {
 					const msg = (d && d.msg) || '请求失败';
 					if (options.hint !== false) pageHelper.showModal(msg);
 					reject(d || { code: -1, msg });
 				}
 			},
 			fail(err) {
 				if (options.title) wx.hideLoading();
 				const msg = (err && err.errMsg) || '网络错误';
 				if (options.hint !== false) pageHelper.showModal(msg);
 				reject({ code: -1, msg });
 			}
 		});
 	});
 }

 module.exports = {
 	CODE,
 	dataList,
 	callCloud,
 	callCloudSumbit,
 	callCloudData,
 	callCloudSumbitAsync,
 	callApi,
 	transTempPics,
 	transTempPicOne
 }
