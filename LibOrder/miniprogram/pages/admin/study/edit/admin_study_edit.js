const AdminBiz = require('../../../../biz/admin_biz.js');
const pageHelper = require('../../../../helper/page_helper.js');
const cloudHelper = require('../../../../helper/cloud_helper.js');
const setting = require('../../../../setting/setting.js');
const formSetHelper = require('../../../../cmpts/public/form/form_set_helper.js');
const skin = require('../../../../projects/A00/skin/skin.js');

Page({
	data: {
		isLoad: false,
		id: null,
		formTitle: '',
		formDesc: '',
		formOrder: '9999',
		formStyleSet: { pic: '', desc: '' },
		formContent: [{ type: 'text', val: '' }],
		formDaysSet: [],
		formFormSet: formSetHelper.defaultForm(skin.DEFAULT_FORMS),
		contentDesc: '未填写',
	},

	onLoad: async function (options) {
		if (!AdminBiz.isAdmin(this)) return;
		pageHelper.getOptions(this, options);
		AdminBiz.setContentDesc(this);
		await this._loadDetail();
		this._setBarTitle();
	},

	_loadDetail: async function () {
		let id = this.data.id;
		if (!id) {
			pageHelper.formSetBarTitleByAddEdit(null, '后台-自习室');
			return;
		}
		pageHelper.formSetBarTitleByAddEdit(id, '后台-自习室');
		let room = await cloudHelper.callCloudData('admin/study_room_detail', { id }, { title: 'bar' });
		if (!room) {
			this.setData({ isLoad: null });
			return;
		}
		this.setData({
			isLoad: true,
			formTitle: room.ROOM_TITLE,
			formDesc: room.ROOM_DESC || '',
			formOrder: String(room.ROOM_ORDER != null ? room.ROOM_ORDER : 9999),
			formStyleSet: room.ROOM_STYLE_SET || { pic: '', desc: '' },
			formContent: room.ROOM_CONTENT && room.ROOM_CONTENT.length ? room.ROOM_CONTENT : [{ type: 'text', val: '' }],
			formDaysSet: room.STUDY_DAYS_SET || [],
			formFormSet: room.ROOM_FORM_SET || formSetHelper.defaultForm(skin.DEFAULT_FORMS),
		});
		AdminBiz.setContentDesc(this);
	},

	_setBarTitle: function () {
		// titles set in _loadDetail via formSetBarTitleByAddEdit
	},

	onShow: function () {
		AdminBiz.setContentDesc(this);
	},

	onPullDownRefresh: async function () {
		await this._loadDetail();
		wx.stopPullDownRefresh();
	},

	bindFormSetCmpt: function (e) {
		this.setData({ formFormSet: e.detail });
	},

	_uploadDraftAssets: async function () {
		let draft = 'study' + Date.now();
		let formStyleSet = JSON.parse(JSON.stringify(this.data.formStyleSet));
		if (formStyleSet.pic) {
			formStyleSet.pic = await cloudHelper.transTempPicOne(formStyleSet.pic, setting.MEET_PIC_PATH, draft, false);
		}
		let formContent = JSON.parse(JSON.stringify(this.data.formContent));
		let paths = [];
		for (let k in formContent) {
			if (formContent[k].type === 'img') paths.push(formContent[k].val);
		}
		if (paths.length) {
			paths = await cloudHelper.transTempPics(paths, setting.MEET_PIC_PATH, draft);
			let i = 0;
			for (let k in formContent) {
				if (formContent[k].type === 'img') {
					formContent[k].val = paths[i++];
				}
			}
		}
		return { formStyleSet, formContent };
	},

	_uploadForExisting: async function (roomId) {
		let formStyleSet = JSON.parse(JSON.stringify(this.data.formStyleSet));
		if (
			formStyleSet.pic &&
			(formStyleSet.pic.includes('tmp') || formStyleSet.pic.includes('temp') || formStyleSet.pic.includes('wxfile'))
		) {
			formStyleSet.pic = await cloudHelper.transTempPicOne(formStyleSet.pic, setting.MEET_PIC_PATH, roomId, false);
		}
		let formContent = JSON.parse(JSON.stringify(this.data.formContent));
		let paths = [];
		for (let k in formContent) {
			if (formContent[k].type === 'img') paths.push(formContent[k].val);
		}
		if (paths.length) {
			paths = await cloudHelper.transTempPics(paths, setting.MEET_PIC_PATH, roomId);
			let j = 0;
			for (let k in formContent) {
				if (formContent[k].type === 'img') {
					formContent[k].val = paths[j++];
				}
			}
		}
		return { formStyleSet, formContent };
	},

	bindFormAddSubmit: async function () {
		if (!AdminBiz.isAdmin(this)) return;
		let t = this.data.formTitle.trim();
		if (!t) return pageHelper.showModal('请填写名称');
		if (!this.data.formStyleSet.pic) return pageHelper.showModal('请设置封面');
		if (!this.data.formDaysSet.length) return pageHelper.showModal('请配置可预约时段');
		if (!this.data.formFormSet.length) return pageHelper.showModal('请至少设置一项用户填写资料');
		if (this.data.contentDesc.includes('未填写')) return pageHelper.showModal('请填写详细介绍');
		try {
			wx.showLoading({ title: '提交中', mask: true });
			let { formStyleSet, formContent } = await this._uploadDraftAssets();
			let params = {
				title: t,
				desc: this.data.formDesc || '',
				order: parseInt(this.data.formOrder, 10) || 9999,
				daysSet: this.data.formDaysSet,
				formSet: this.data.formFormSet,
				styleSet: formStyleSet,
				content: formContent,
			};
			await cloudHelper.callCloudSumbit('admin/study_room_insert', params, { title: '提交中' });
			wx.hideLoading();
			pageHelper.showSuccToast('添加成功', 1500, () => wx.navigateBack());
		} catch (e) {
			wx.hideLoading();
			console.error(e);
		}
	},

	bindFormEditSubmit: async function () {
		if (!AdminBiz.isAdmin(this)) return;
		let id = this.data.id;
		let t = this.data.formTitle.trim();
		if (!t || !id) return pageHelper.showModal('请填写名称');
		if (!this.data.formStyleSet.pic) return pageHelper.showModal('请设置封面');
		if (!this.data.formDaysSet.length) return pageHelper.showModal('请配置可预约时段');
		if (!this.data.formFormSet.length) return pageHelper.showModal('请至少设置一项用户填写资料');
		if (this.data.contentDesc.includes('未填写')) return pageHelper.showModal('请填写详细介绍');
		try {
			wx.showLoading({ title: '保存中', mask: true });
			let { formStyleSet, formContent } = await this._uploadForExisting(id);
			await cloudHelper.callCloudSumbit(
				'admin/study_room_edit',
				{
					id,
					title: t,
					desc: this.data.formDesc || '',
					order: parseInt(this.data.formOrder, 10) || 9999,
					daysSet: this.data.formDaysSet,
					formSet: this.data.formFormSet,
					styleSet: formStyleSet,
					content: formContent,
				},
				{ title: '保存中' }
			);
			wx.hideLoading();
			pageHelper.showSuccToast('保存成功', 1500, () => wx.navigateBack());
		} catch (e) {
			wx.hideLoading();
			console.error(e);
		}
	},

	url: function (e) {
		pageHelper.url(e, this);
	},
});
