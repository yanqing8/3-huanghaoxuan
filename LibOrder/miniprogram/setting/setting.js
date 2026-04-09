 const _cfg = {
 	//### 后端 API（Spring Boot）。开发者工具须关闭域名校验：project.private.config.json 里 urlCheck:false，或 详情→本地设置→不校验合法域名
 	API_BASE_URL: 'http://192.168.1.3:8080',
	// 仅在后端未配置微信 app-id/secret 时用 true（任意 openId 换 JWT）。已配微信时请 false，否则会先打 dev-login 再自动回退 wx-login
	USE_DEV_LOGIN: false,
 	DEV_OPEN_ID: 'dev-openid-1',

	//### 腾讯地图 LBS
	MAP_KEY: 'QBHBZ-J2BCV-MBRPY-5M4JB-RG2NQ-NCB7Z',
	MAP_SK: 'nG8qIXp59j404eNHmjxWt1tU7Dyy1hYa',

 	//### 原云环境（已弃用，可留空）
 	CLOUD_ID: '',

 	// #### 版本信息 
 	VER: 'build 2022.02',

 	// #### 系统参数
 	PID: 'A00',
 	IS_SUB: false,

 	// #### setup相关 
 	SETUP_PIC_PATH: 'setup/pic/',

 	// #### 预约相关
 	MEET_CAN_NULL_TIME: false, // 是否允许有无时段的日期保存和展示  
 	MEET_PIC_PATH: 'meet/pic/',

 	//#################  
 	CHECK_CONTENT: false, //图片文字是否校验  

 	// ### 内容安全
 	CLIENT_CHECK_CONTENT: false, //前台图片文字是否校验
 	ADMIN_CHECK_CONTENT: false, //后台图片文字是否校验 


 	IMG_UPLOAD_SIZE: 20, //图片上传大小M兆   


 	// #### 缓存相关
 	CACHE_IS_LIST: true, //列表是否缓存
 	CACHE_LIST_TIME: 60 * 30, //列表缓存时间秒  


 	// #### 资讯相关
 	NEWS_PIC_PATH: 'news/pic/',


 	// #### 后台相关
 	ADMIN_TOKEN_EXPIRE: 3600 * 2, //管理员过期时间2小时有效 秒  

 };

_cfg.fixUrl = function (url) {
	if (!url) return '';
	if (url.startsWith('http://') || url.startsWith('https://')) return url;
	return _cfg.API_BASE_URL.replace(/\/$/, '') + url;
};

module.exports = _cfg;