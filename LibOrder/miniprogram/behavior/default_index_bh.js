const pageHelper = require('../helper/page_helper.js');
const cloudHelper = require('../helper/cloud_helper.js');
const setting = require('../setting/setting.js');
const mock = require('../common/mock_data.js');
const QQMapWX = require('../lib/qqmap-wx.js');

const mapSdk = new QQMapWX({ key: setting.MAP_KEY, sk: setting.MAP_SK });

function formatDistance(m) {
	if (m == null || isNaN(m)) return '—';
	if (m < 1000) return Math.round(m) + 'm';
	return (m / 1000).toFixed(1) + 'km';
}

module.exports = Behavior({
	data: {
		shopList: [],
		locDenied: false,
		isLocating: true,
		currentCity: '',
		userLat: null,
		userLng: null,

		showLocPicker: false,
		locSearchKeyword: '',
		locSearchResults: [],
		hotCities: mock.HOT_CITIES,
		isSearching: false,
	},

	methods: {
		onLoad() {
			if (setting.IS_SUB) wx.hideHomeButton();
			this._locateAndLoad();
		},

		_locateAndLoad() {
			this.setData({ isLocating: true });
			wx.getLocation({
				type: 'gcj02',
				success: (res) => {
					this._onLocationOk(res.latitude, res.longitude, false);
				},
				fail: () => {
					const c = mock.MAP_CENTER;
					this._onLocationOk(c.latitude, c.longitude, true);
				},
			});
		},

		_onLocationOk(lat, lng, denied) {
			this.setData({ userLat: lat, userLng: lng, locDenied: denied });
			this._reverseGeocode(lat, lng);
			this._loadShopList(lat, lng, denied);
		},

		_reverseGeocode(lat, lng) {
			mapSdk.reverseGeocoder({
				location: { latitude: lat, longitude: lng },
				success: (res) => {
					this.setData({
						currentCity: res.city || res.district || '未知城市',
						isLocating: false,
					});
				},
				fail: () => {
					this.setData({ currentCity: '定位失败', isLocating: false });
				},
			});
		},

		async _loadShopList(userLat, userLng, usedFallback) {
			try {
				const params = {};
				if (userLat != null) params.latitude = userLat;
				if (userLng != null) params.longitude = userLng;
				const res = await cloudHelper.callApi('GET', '/api/shop/list', params, { hint: false });
				if (res && res.list) {
					const list = res.list.map((s) => ({
						...s,
						cover: setting.fixUrl(s.cover),
						distanceMeters: s.distance || 0,
						distance: formatDistance(s.distance || 0),
					}));
					this.setData({ shopList: list, locDenied: !!usedFallback, isLocating: false });
				}
			} catch (err) {
				console.warn('[shop/list]', err);
				this.setData({ shopList: [], isLocating: false });
			}
		},

		bindCityTap() {
			this.setData({
				showLocPicker: true,
				locSearchKeyword: '',
				locSearchResults: [],
				isSearching: false,
			});
		},

		bindCloseLocPicker() {
			this.setData({ showLocPicker: false });
		},

		bindRelocate() {
			this.setData({ showLocPicker: false });
			this._locateAndLoad();
		},

		bindLocSearchInput(e) {
			const keyword = e.detail.value;
			this.setData({ locSearchKeyword: keyword });
			if (!keyword || keyword.length < 2) {
				this.setData({ locSearchResults: [], isSearching: false });
				return;
			}
			this.setData({ isSearching: true });
			if (this._searchTimer) clearTimeout(this._searchTimer);
			this._searchTimer = setTimeout(() => {
				mapSdk.getSuggestion({
					keyword,
					success: (res) => {
						const results = (res.data || []).map((item, idx) => ({
							id: idx,
							title: item.title,
							address: item.address,
							latitude: item.location ? item.location.lat : null,
							longitude: item.location ? item.location.lng : null,
							city: item.city || '',
						}));
						this.setData({ locSearchResults: results, isSearching: false });
					},
					fail: () => {
						this.setData({ locSearchResults: [], isSearching: false });
					},
				});
			}, 300);
		},

		bindLocSearchClear() {
			this.setData({ locSearchKeyword: '', locSearchResults: [], isSearching: false });
		},

		bindLocSelect(e) {
			const idx = pageHelper.dataset(e, 'idx');
			const item = this.data.locSearchResults[idx];
			if (!item || !item.latitude) return;
			this.setData({
				showLocPicker: false,
				currentCity: item.city || item.title,
				userLat: item.latitude,
				userLng: item.longitude,
				locDenied: false,
			});
			this._loadShopList(item.latitude, item.longitude, false);
		},

		bindHotCityTap(e) {
			const idx = pageHelper.dataset(e, 'idx');
			const city = this.data.hotCities[idx];
			if (!city) return;
			this.setData({
				showLocPicker: false,
				currentCity: city.name + '市',
				userLat: city.latitude,
				userLng: city.longitude,
				locDenied: false,
			});
			this._loadShopList(city.latitude, city.longitude, false);
		},

		bindShopTap(e) {
			const id = pageHelper.dataset(e, 'id');
			if (!id) return;
			wx.navigateTo({ url: '../../shop/detail/shop_detail?id=' + id });
		},

		onShow() {},

		onPullDownRefresh() {
			this._locateAndLoad();
			wx.stopPullDownRefresh();
		},

		url(e) {
			pageHelper.url(e, this);
		},
	},
});
