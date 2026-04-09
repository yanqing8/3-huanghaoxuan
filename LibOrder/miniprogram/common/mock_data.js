/**
 * 小程序静态 UI 演示用假数据（不接后端时可全站引用）
 */

const MAP_CENTER = {
	latitude: 30.67,
	longitude: 104.065,
};

const HOT_CITIES = [
	{ name: '北京', latitude: 39.9042, longitude: 116.4074 },
	{ name: '上海', latitude: 31.2304, longitude: 121.4737 },
	{ name: '广州', latitude: 23.1291, longitude: 113.2644 },
	{ name: '深圳', latitude: 22.5431, longitude: 114.0579 },
	{ name: '成都', latitude: 30.5728, longitude: 104.0668 },
	{ name: '杭州', latitude: 30.2741, longitude: 120.1551 },
	{ name: '武汉', latitude: 30.5928, longitude: 114.3055 },
	{ name: '西安', latitude: 34.3416, longitude: 108.9398 },
	{ name: '重庆', latitude: 29.5630, longitude: 106.5516 },
	{ name: '南京', latitude: 32.0603, longitude: 118.7969 },
	{ name: '长沙', latitude: 28.2282, longitude: 112.9388 },
	{ name: '天津', latitude: 39.3434, longitude: 117.3616 },
];

const MOCK_SHOPS = [
	{
		id: 'shop-1',
		name: '静心自习室（春熙店）',
		address: '锦江区东大街 188 号 3F',
		phone: '028-88886666',
		cover: '/images/default_cover_pic.gif',
		open: true,
		latitude: 30.6712,
		longitude: 104.0642,
		rating: 4.8,
		tags: ['24H', 'WiFi', '空调'],
		desc: '24 小时空调、静音地毯、独立台灯，适合备考冲刺。',
		rooms: [
			{ id: 'study-mock-1', title: '阳光自习区', hint: '靠窗 · 32 座' },
			{ id: 'study-mock-2', title: '静音小黑屋', hint: '无窗 · 18 座' },
		],
	},
	{
		id: 'shop-2',
		name: '拾光书房（高新店）',
		address: '高新区天府大道北段 1700 号',
		phone: '028-88887777',
		cover: '/images/default_cover_pic.gif',
		open: true,
		latitude: 30.558,
		longitude: 104.066,
		rating: 4.5,
		tags: ['咖啡', 'WiFi'],
		desc: '咖啡简餐、千兆 Wi-Fi，周末延长营业。',
		rooms: [{ id: 'study-mock-1', title: '开放自习大厅', hint: '联排 · 48 座' }],
	},
	{
		id: 'shop-3',
		name: '学海无涯自习室',
		address: '武侯区科华北路 62 号力宝大厦 5F',
		phone: '028-88889999',
		cover: '/images/default_cover_pic.gif',
		open: true,
		latitude: 30.6283,
		longitude: 104.0833,
		rating: 4.6,
		tags: ['独立隔间', '充电', '储物柜'],
		desc: '每人独立隔间，配备台灯和充电插座。',
		rooms: [
			{ id: 'study-mock-1', title: 'VIP 独立间', hint: '隔间 · 16 座' },
			{ id: 'study-mock-2', title: '普通开放区', hint: '开放 · 40 座' },
		],
	},
	{
		id: 'shop-4',
		name: '慢时光·共享自习室',
		address: '青羊区太升南路 288 号锦天国际 8F',
		phone: '028-88880000',
		cover: '/images/default_cover_pic.gif',
		open: false,
		latitude: 30.6735,
		longitude: 104.0603,
		rating: 4.3,
		tags: ['安静', '夜间'],
		desc: '深夜学习好去处，22:00 后提供免费茶水。',
		rooms: [{ id: 'study-mock-1', title: '夜间自习厅', hint: '开放 · 30 座' }],
	},
];

const DEFAULT_FORM_SET = [
	{
		type: 'line',
		title: '姓名',
		desc: '请填写您的姓名',
		must: true,
		len: 50,
		onlySet: { mode: 'all', cnt: -1 },
		selectOptions: ['', ''],
		mobileTruth: true,
		checkBoxLimit: 2,
	},
	{
		type: 'line',
		title: '手机',
		desc: '请填写手机号码',
		must: true,
		len: 50,
		onlySet: { mode: 'all', cnt: -1 },
		selectOptions: ['', ''],
		mobileTruth: true,
		checkBoxLimit: 2,
	},
];

function buildSeats() {
	const seats = [];
	for (let i = 1; i <= 8; i++) {
		seats.push({
			_id: 'seat-' + i,
			SEAT_LABEL: 'A' + (i < 10 ? '0' + i : '' + i),
			free: i !== 3 && i !== 7,
		});
	}
	return seats;
}

function getMockRoom(roomId) {
	const title = roomId === 'study-mock-2' ? '静音小黑屋' : '阳光自习区';
	return {
		ROOM_TITLE: title,
		ROOM_DESC: '到店支付，请按时签到。禁止饮食、外放声音。',
		ROOM_CONTENT: [
			{ type: 'text', val: '营业时间 08:00 - 23:00。储物柜位于前台旁。' },
		],
		STUDY_DAYS_SET: [
			{
				day: '2026-04-15',
				dayDesc: '4月15日 周二',
				times: [
					{
						start: '09:00',
						end: '12:00',
						status: 1,
						seats: buildSeats(),
					},
					{
						start: '14:00',
						end: '18:00',
						status: 1,
						seats: buildSeats(),
					},
				],
				_seatsLoaded: true,
			},
			{
				day: '2026-04-16',
				dayDesc: '4月16日 周三',
				times: [
					{
						start: '09:00',
						end: '22:00',
						status: 1,
						seats: buildSeats(),
					},
				],
				_seatsLoaded: true,
			},
		],
	};
}

function getMeetForJoin(roomId, day, start, end, seatId) {
	return {
		MEET_TITLE: (roomId === 'study-mock-2' ? '静音小黑屋' : '阳光自习区') + ' · 座位预约',
		dayDesc: day + '（演示）',
		slotStart: '08:00',
		slotEnd: '23:00',
		myForms: {},
		MEET_FORM_SET: DEFAULT_FORM_SET,
	};
}

function getShopById(shopId) {
	return MOCK_SHOPS.find((s) => s.id === shopId) || MOCK_SHOPS[0];
}

const MOCK_MY_BOOKINGS = [
	{
		_id: 'book-1',
		BOOK_DAY: '2026-04-15',
		BOOK_TIME_START: '09:00',
		BOOK_TIME_END: '12:00',
		BOOK_ROOM_ID: 'study-mock-1',
		BOOK_ROOM_TITLE: '阳光自习区',
		BOOK_SEAT_LABEL: 'A05',
		BOOK_STATUS: 1,
		BOOK_CODE: 'DEMO20260415001',
		shopName: '静心自习室（春熙店）',
		BOOK_FORMS: [
			{ title: '姓名', val: '张三' },
			{ title: '手机', val: '138****8888' },
		],
	},
	{
		_id: 'book-2',
		BOOK_DAY: '2026-04-14',
		BOOK_TIME_START: '14:00',
		BOOK_TIME_END: '18:00',
		BOOK_ROOM_ID: 'study-mock-2',
		BOOK_ROOM_TITLE: '静音小黑屋',
		BOOK_SEAT_LABEL: 'B02',
		BOOK_STATUS: 10,
		BOOK_CODE: 'DEMO20260414002',
		shopName: '静心自习室（春熙店）',
		BOOK_FORMS: [],
	},
];

function getMockBookingDetail(id) {
	const row = MOCK_MY_BOOKINGS.find((b) => b._id === id) || MOCK_MY_BOOKINGS[0];
	return { ...row };
}

module.exports = {
	MAP_CENTER,
	HOT_CITIES,
	MOCK_SHOPS,
	MOCK_MY_BOOKINGS,
	getShopById,
	getMockRoom,
	getMeetForJoin,
	getMockBookingDetail,
};
