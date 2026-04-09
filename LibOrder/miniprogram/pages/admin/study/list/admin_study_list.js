const AdminBiz = require('../../../../biz/admin_biz.js');
const pageHelper = require('../../../../helper/page_helper.js');
const cloudHelper = require('../../../../helper/cloud_helper.js');
Page({
	data: {},
	onLoad: async function () {
		if (!AdminBiz.isAdmin(this)) return;
		this.setData({
			sortItems: [],
			sortMenus: [
				{ label: '全部', type: '', value: '' },
				{ label: '开放预约', type: 'status', value: 1 },
				{ label: '已停用', type: 'status', value: 9 },
				{ label: '已关闭', type: 'status', value: 10 },
			],
		});
	},
	onShow: async function () {},
	url: async function (e) {
		pageHelper.url(e, this);
	},
	bindCommListCmpt: function (e) {
		pageHelper.commListListener(this, e);
	},
	bindMoreSelectTap: async function (e) {
		let roomId = pageHelper.dataset(e, 'id');
		wx.showActionSheet({
			itemList: ['用户侧预览'],
			success: res => {
				if (res.tapIndex === 0) {
					wx.navigateTo({
						url: pageHelper.fmtURLByPID('/pages/study/detail/study_detail?id=' + roomId),
					});
				}
			},
		});
	},
	bindStatusSelectTap: async function (e) {
		let roomId = pageHelper.dataset(e, 'id');
		wx.showActionSheet({
			itemList: ['开放预约', '停止预约(用户可见)', '关闭(用户不可见)', '删除', '置顶', '取消置顶'],
			success: async res => {
				switch (res.tapIndex) {
					case 0:
						await this._setStatus(roomId, 1);
						break;
					case 1:
						await this._setStatus(roomId, 9);
						break;
					case 2:
						await this._setStatus(roomId, 10);
						break;
					case 3:
						await this._del(roomId);
						break;
					case 4:
						await this._setSort(roomId, 0);
						break;
					case 5:
						await this._setSort(roomId, 9999);
						break;
				}
			},
		});
	},
	_setSort: async function (roomId, sort) {
		if (!AdminBiz.isAdmin(this) || !roomId) return;
		try {
			await cloudHelper.callCloudSumbit('admin/study_room_sort', { roomId, sort }, { title: '请稍候' }).then(() => {
				pageHelper.modifyListNode(roomId, this.data.dataList.list, 'ROOM_ORDER', sort, '_id');
				this.setData({ dataList: this.data.dataList });
				pageHelper.showSuccToast('设置成功');
			});
		} catch (e) {
			console.log(e);
		}
	},
	_del: async function (roomId) {
		if (!AdminBiz.isAdmin(this) || !roomId) return;
		let that = this;
		let callback = async function () {
			try {
				await cloudHelper.callCloudSumbit('admin/study_room_del', { roomId }, { title: '删除中' }).then(() => {
					pageHelper.delListNode(roomId, that.data.dataList.list, '_id');
					that.data.dataList.total--;
					that.setData({ dataList: that.data.dataList });
					pageHelper.showSuccToast('删除成功');
				});
			} catch (e) {
				console.log(e);
			}
		};
		pageHelper.showConfirm('确认删除？删除不可恢复', callback);
	},
	_setStatus: async function (roomId, status) {
		if (!AdminBiz.isAdmin(this) || !roomId) return;
		try {
			await cloudHelper.callCloudSumbit('admin/study_room_status', { roomId, status }, { title: '请稍候' }).then(() => {
				pageHelper.modifyListNode(roomId, this.data.dataList.list, 'ROOM_STATUS', status, '_id');
				this.setData({ dataList: this.data.dataList });
				pageHelper.showSuccToast('设置成功');
			});
		} catch (e) {
			console.log(e);
		}
	},
});
