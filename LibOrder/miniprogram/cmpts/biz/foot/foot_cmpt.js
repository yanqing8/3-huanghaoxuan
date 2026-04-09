const setting = require('../../../setting/setting.js');

Component({
	options: {
		addGlobalClass: true
	},
	properties: {
		color: {
			type: String,
			value: ''
		},
	},
	data: {},
	lifetimes: {
		ready: async function () {
			this.setData({
				ver: setting.VER
			});
		},
	},
	methods: {}
})