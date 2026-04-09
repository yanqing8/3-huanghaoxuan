/**
 * 腾讯地图 WebService API 轻量封装（微信小程序端）
 *
 * 使用前须在「微信公众平台 → 开发 → 开发管理 → 服务器域名」中
 * 将 https://apis.map.qq.com 添加到 request 合法域名；
 * 开发阶段可在开发者工具「详情 → 本地设置」勾选「不校验合法域名」。
 *
 * 若 KEY 启用了「签名校验」，构造时须同时传入 sk，SDK 会自动计算 sig。
 */

// ────────────── MD5 (RFC 1321) ──────────────

function md5(string) {
	function utf8Encode(s) {
		var r = '';
		for (var i = 0; i < s.length; i++) {
			var c = s.charCodeAt(i);
			if (c < 128) {
				r += String.fromCharCode(c);
			} else if (c < 2048) {
				r += String.fromCharCode((c >> 6) | 192);
				r += String.fromCharCode((c & 63) | 128);
			} else {
				r += String.fromCharCode((c >> 12) | 224);
				r += String.fromCharCode(((c >> 6) & 63) | 128);
				r += String.fromCharCode((c & 63) | 128);
			}
		}
		return r;
	}

	function add32(a, b) {
		return (a + b) & 0xffffffff;
	}

	function cmn(q, a, b, x, s, t) {
		a = add32(add32(a, q), add32(x, t));
		return add32((a << s) | (a >>> (32 - s)), b);
	}
	function ff(a, b, c, d, x, s, t) { return cmn((b & c) | (~b & d), a, b, x, s, t); }
	function gg(a, b, c, d, x, s, t) { return cmn((b & d) | (c & ~d), a, b, x, s, t); }
	function hh(a, b, c, d, x, s, t) { return cmn(b ^ c ^ d, a, b, x, s, t); }
	function ii(a, b, c, d, x, s, t) { return cmn(c ^ (b | ~d), a, b, x, s, t); }

	function cycle(x, k) {
		var a = x[0], b = x[1], c = x[2], d = x[3];

		a=ff(a,b,c,d,k[ 0], 7,-680876936);  d=ff(d,a,b,c,k[ 1],12,-389564586);
		c=ff(c,d,a,b,k[ 2],17, 606105819);  b=ff(b,c,d,a,k[ 3],22,-1044525330);
		a=ff(a,b,c,d,k[ 4], 7,-176418897);  d=ff(d,a,b,c,k[ 5],12, 1200080426);
		c=ff(c,d,a,b,k[ 6],17,-1473231341); b=ff(b,c,d,a,k[ 7],22,-45705983);
		a=ff(a,b,c,d,k[ 8], 7, 1770035416); d=ff(d,a,b,c,k[ 9],12,-1958414417);
		c=ff(c,d,a,b,k[10],17,-42063);       b=ff(b,c,d,a,k[11],22,-1990404162);
		a=ff(a,b,c,d,k[12], 7, 1804603682); d=ff(d,a,b,c,k[13],12,-40341101);
		c=ff(c,d,a,b,k[14],17,-1502002290); b=ff(b,c,d,a,k[15],22, 1236535329);

		a=gg(a,b,c,d,k[ 1], 5,-165796510);  d=gg(d,a,b,c,k[ 6], 9,-1069501632);
		c=gg(c,d,a,b,k[11],14, 643717713);  b=gg(b,c,d,a,k[ 0],20,-373897302);
		a=gg(a,b,c,d,k[ 5], 5,-701558691);  d=gg(d,a,b,c,k[10], 9, 38016083);
		c=gg(c,d,a,b,k[15],14,-660478335);  b=gg(b,c,d,a,k[ 4],20,-405537848);
		a=gg(a,b,c,d,k[ 9], 5, 568446438);  d=gg(d,a,b,c,k[14], 9,-1019803690);
		c=gg(c,d,a,b,k[ 3],14,-187363961);  b=gg(b,c,d,a,k[ 8],20, 1163531501);
		a=gg(a,b,c,d,k[13], 5,-1444681467); d=gg(d,a,b,c,k[ 2], 9,-51403784);
		c=gg(c,d,a,b,k[ 7],14, 1735328473); b=gg(b,c,d,a,k[12],20,-1926607734);

		a=hh(a,b,c,d,k[ 5], 4,-378558);      d=hh(d,a,b,c,k[ 8],11,-2022574463);
		c=hh(c,d,a,b,k[11],16, 1839030562);  b=hh(b,c,d,a,k[14],23,-35309556);
		a=hh(a,b,c,d,k[ 1], 4,-1530992060);  d=hh(d,a,b,c,k[ 4],11, 1272893353);
		c=hh(c,d,a,b,k[ 7],16,-155497632);   b=hh(b,c,d,a,k[10],23,-1094730640);
		a=hh(a,b,c,d,k[13], 4, 681279174);   d=hh(d,a,b,c,k[ 0],11,-358537222);
		c=hh(c,d,a,b,k[ 3],16,-722521979);   b=hh(b,c,d,a,k[ 6],23, 76029189);
		a=hh(a,b,c,d,k[ 9], 4,-640364487);   d=hh(d,a,b,c,k[12],11,-421815835);
		c=hh(c,d,a,b,k[15],16, 530742520);   b=hh(b,c,d,a,k[ 2],23,-995338651);

		a=ii(a,b,c,d,k[ 0], 6,-198630844);   d=ii(d,a,b,c,k[ 7],10, 1126891415);
		c=ii(c,d,a,b,k[14],15,-1416354905);  b=ii(b,c,d,a,k[ 5],21,-57434055);
		a=ii(a,b,c,d,k[12], 6, 1700485571);  d=ii(d,a,b,c,k[ 3],10,-1894986606);
		c=ii(c,d,a,b,k[10],15,-1051523);      b=ii(b,c,d,a,k[ 1],21,-2054922799);
		a=ii(a,b,c,d,k[ 8], 6, 1873313359);  d=ii(d,a,b,c,k[15],10,-30611744);
		c=ii(c,d,a,b,k[ 6],15,-1560198380);  b=ii(b,c,d,a,k[13],21, 1309151649);
		a=ii(a,b,c,d,k[ 4], 6,-145523070);   d=ii(d,a,b,c,k[11],10,-1120210379);
		c=ii(c,d,a,b,k[ 2],15, 718787259);   b=ii(b,c,d,a,k[ 9],21,-343485551);

		x[0]=add32(a,x[0]); x[1]=add32(b,x[1]);
		x[2]=add32(c,x[2]); x[3]=add32(d,x[3]);
	}

	function blk(s) {
		var a = [];
		for (var i = 0; i < 64; i += 4)
			a[i >> 2] = s.charCodeAt(i) + (s.charCodeAt(i+1)<<8) + (s.charCodeAt(i+2)<<16) + (s.charCodeAt(i+3)<<24);
		return a;
	}

	function rhex(n) {
		var h = '0123456789abcdef', s = '';
		for (var j = 0; j < 4; j++)
			s += h.charAt((n >> (j*8+4)) & 0xf) + h.charAt((n >> (j*8)) & 0xf);
		return s;
	}

	var str = utf8Encode(string);
	var n = str.length;
	var st = [1732584193, -271733879, -1732584194, 271733878];
	var i;
	for (i = 64; i <= n; i += 64) cycle(st, blk(str.substring(i-64, i)));
	str = str.substring(i - 64);
	var tail = [0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0];
	for (i = 0; i < str.length; i++)
		tail[i>>2] |= str.charCodeAt(i) << ((i%4)<<3);
	tail[i>>2] |= 0x80 << ((i%4)<<3);
	if (i > 55) { cycle(st, tail); for (i=0;i<16;i++) tail[i]=0; }
	tail[14] = n * 8;
	cycle(st, tail);
	return rhex(st[0]) + rhex(st[1]) + rhex(st[2]) + rhex(st[3]);
}

// ────────────── QQMapWX SDK ──────────────

class QQMapWX {
	constructor(options) {
		this.key = (options && options.key) || '';
		this.sk = (options && options.sk) || '';
	}

	/**
	 * 按腾讯要求计算签名：sig = md5(path + "?" + 按key升序拼接的参数 + sk)
	 */
	_sign(path, params) {
		if (!this.sk) return params;
		var keys = Object.keys(params).sort();
		var qs = keys.map(function (k) { return k + '=' + params[k]; }).join('&');
		var sig = md5(path + '?' + qs + this.sk);
		params.sig = sig;
		return params;
	}

	reverseGeocoder(options) {
		var loc = options.location || {};
		var path = '/ws/geocoder/v1/';
		var params = {
			get_poi: 0,
			key: this.key,
			location: loc.latitude + ',' + loc.longitude,
		};
		this._sign(path, params);

		wx.request({
			url: 'https://apis.map.qq.com' + path,
			data: params,
			success: function (res) {
				if (res.data && res.data.status === 0) {
					var r = res.data.result;
					var ac = r.address_component || {};
					options.success &&
						options.success({
							result: r,
							city: ac.city || '',
							district: ac.district || '',
							address:
								(r.formatted_addresses && r.formatted_addresses.recommend) ||
								r.address || '',
						});
				} else {
					options.fail && options.fail(res.data || { message: '逆地理编码失败' });
				}
			},
			fail: function (err) {
				options.fail && options.fail(err);
			},
			complete: options.complete,
		});
	}

	getSuggestion(options) {
		var path = '/ws/place/v1/suggestion/';
		var params = {
			key: this.key,
			keyword: options.keyword || '',
			policy: 1,
			region: options.region || '',
		};
		this._sign(path, params);

		wx.request({
			url: 'https://apis.map.qq.com' + path,
			data: params,
			success: function (res) {
				if (res.data && res.data.status === 0) {
					options.success && options.success({ data: res.data.data || [] });
				} else {
					options.fail && options.fail(res.data || { message: '地点搜索失败' });
				}
			},
			fail: function (err) {
				options.fail && options.fail(err);
			},
			complete: options.complete,
		});
	}
}

module.exports = QQMapWX;
