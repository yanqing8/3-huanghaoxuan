const AdminBiz = require('../../../../biz/admin_biz.js');
const pageHelper = require('../../../../helper/page_helper.js');
const cloudHelper = require('../../../../helper/cloud_helper.js');

Page({
	data: {
		roomId: '',
		list: [],

		// batch add
		prefix: '',
		numStart: '',
		numEnd: '',
		padLen: 2,
		previewList: [],

		// edit
		editId: '',
		editLabel: '',
	},

	onLoad: async function (options) {
		if (!AdminBiz.isAdmin(this)) return;
		if (!options.id) return pageHelper.showModal('缺少自习室');
		this.setData({ roomId: options.id });
		await this._load();
	},

	_load: async function () {
		let list = await cloudHelper.callCloudData('admin/study_seat_list', { roomId: this.data.roomId }, { title: 'bar' });
		this.setData({ list: list || [] });
	},

	url: function (e) {
		pageHelper.url(e, this);
	},

	// --- batch input ---
	bindPrefixInput: function (e) {
		this.setData({ prefix: e.detail.value });
		this._buildPreview();
	},
	bindNumStartInput: function (e) {
		this.setData({ numStart: e.detail.value });
		this._buildPreview();
	},
	bindNumEndInput: function (e) {
		this.setData({ numEnd: e.detail.value });
		this._buildPreview();
	},
	bindPadLenInput: function (e) {
		this.setData({ padLen: parseInt(e.detail.value) || 0 });
		this._buildPreview();
	},

	_padNum: function (n, len) {
		let s = String(n);
		while (s.length < len) s = '0' + s;
		return s;
	},

	_buildPreview: function () {
		let { prefix, numStart, numEnd, padLen } = this.data;
		let s = parseInt(numStart);
		let e = parseInt(numEnd);
		if (isNaN(s) || isNaN(e) || s > e) {
			this.setData({ previewList: [] });
			return;
		}
		if (e - s + 1 > 200) {
			this.setData({ previewList: [] });
			pageHelper.showNoneToast('单次最多200个');
			return;
		}
		let existSet = {};
		(this.data.list || []).forEach(function (it) {
			existSet[it.SEAT_LABEL] = true;
		});
		let arr = [];
		for (let i = s; i <= e; i++) {
			let label = prefix + this._padNum(i, padLen);
			arr.push({ label: label, dup: !!existSet[label] });
		}
		this.setData({ previewList: arr });
	},

	bindBatchAdd: async function () {
		let { previewList, roomId } = this.data;
		if (!previewList || previewList.length === 0) {
			return pageHelper.showNoneToast('请先设置编号规则');
		}
		let dups = previewList.filter(function (it) { return it.dup; });
		if (dups.length > 0) {
			let names = dups.map(function (it) { return it.label; }).join(', ');
			return pageHelper.showModal('以下座位已存在：' + names);
		}
		let labels = previewList.map(function (it) { return it.label; });
		try {
			let res = await cloudHelper.callCloudSumbit('admin/study_seat_batch_add', { roomId: roomId, labels: labels }, { title: '批量添加中' });
			this.setData({ prefix: '', numStart: '', numEnd: '', previewList: [] });
			await this._load();
			pageHelper.showNoneToast('已添加 ' + (res.data ? res.data.added : labels.length) + ' 个座位');
		} catch (e) {
			console.log(e);
		}
	},

	// --- edit ---
	bindEditStart: function (e) {
		let id = pageHelper.dataset(e, 'id');
		let label = pageHelper.dataset(e, 'label');
		this.setData({ editId: id, editLabel: label });
	},

	bindEditCancel: function () {
		this.setData({ editId: '', editLabel: '' });
	},

	bindEditLabelInput: function (e) {
		this.setData({ editLabel: e.detail.value });
	},

	bindEditSave: async function () {
		let { editId, editLabel } = this.data;
		let label = (editLabel || '').trim();
		if (!label) return pageHelper.showNoneToast('编号不能为空');
		try {
			await cloudHelper.callCloudSumbit('admin/study_seat_edit', { id: editId, label: label }, { title: '保存中' });
			this.setData({ editId: '', editLabel: '' });
			await this._load();
			pageHelper.showNoneToast('已保存');
		} catch (e) {
			console.log(e);
		}
	},

	// --- toggle / delete ---
	bindToggle: async function (e) {
		let id = pageHelper.dataset(e, 'id');
		let en = pageHelper.dataset(e, 'en');
		let enabled = en == 1 ? 0 : 1;
		try {
			await cloudHelper.callCloudSumbit('admin/study_seat_edit', { id: id, enabled: enabled }, { title: '请稍候' });
			await this._load();
		} catch (e) {
			console.log(e);
		}
	},

	bindDel: async function (e) {
		let id = pageHelper.dataset(e, 'id');
		let that = this;
		let callback = async () => {
			try {
				await cloudHelper.callCloudSumbit('admin/study_seat_del', { id: id }, { title: '删除中' });
				await that._load();
			} catch (err) {
				console.log(err);
			}
		};
		pageHelper.showConfirm('确认删除该座位？', callback);
	},
});
