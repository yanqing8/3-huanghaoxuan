const AdminBiz = require('../../../../biz/admin_biz.js');
const pageHelper = require('../../../../helper/page_helper.js');
const dataHelper = require('../../../../helper/data_helper.js');
const timeHelper = require('../../../../helper/time_helper.js');
const cloudHelper = require('../../../../helper/cloud_helper.js');
const AdminMeetBiz = require('../../../../biz/admin_meet_biz.js');
const setting = require('../../../../setting/setting.js');

Page({
	data: {
		daysTimeOptions: AdminMeetBiz.getDaysTimeOptions(),

		multiDoDay: [],

		hasDays: [],
		lastHasDays: [],
		hasJoinDays: [],

		days: [],

		curIdx: -1,
		curTimesIdx: -1,

		curTimeLimitModalShow: false,
		curTimeIsLimit: false,
		curTimeLimit: 50,

		saveTempModalShow: false,
		formTempName: '',

		cancelModalShow: false,
		formReason: '',

		calYear: 0,
		calMonth: 0,
	},

	onLoad: async function (options) {
		if (!AdminBiz.isAdmin(this)) return;

		let parent = pageHelper.getPrevPage(2);
		if (parent) {
			let formDaysSet = parent.data.formDaysSet;

			let days = [];
			let lastHasDays = [];
			let hasJoinDays = [];
			let now = timeHelper.time('Y-M-D');

			for (let k in formDaysSet) {
				if (formDaysSet[k].day < now)
					lastHasDays.push(formDaysSet[k]);
				else {
					days.push(formDaysSet[k]);
					if (this._checkHasJoinCnt(formDaysSet[k].times))
						hasJoinDays.push(formDaysSet[k].day);
				}
			}

			let d = new Date();
			this.setData({
				hasDays: dataHelper.getArrByKey(lastHasDays, 'day'),
				lastHasDays,
				hasJoinDays,
				days,
				calYear: d.getFullYear(),
				calMonth: d.getMonth() + 1,
			});
			this._syncCalData();
		}
	},

	_setHasJoinDays: function () {
		let days = this.data.days;
		let now = timeHelper.time('Y-M-D');
		let hasJoinDays = [];
		for (let k in days) {
			if (days[k].day < now) continue;
			if (this._checkHasJoinCnt(days[k].times))
				hasJoinDays.push(days[k].day);
		}
		this.setData({ hasJoinDays });
	},

	onReady: function () {},
	onShow: function () {},
	onHide: function () {},
	onUnload: function () {},

	model: function (e) {
		pageHelper.model(this, e);
	},

	_checkHasJoinCnt: function (times) {
		if (!times) return false;
		for (let k in times) {
			let st = times[k].stat;
			if (st && (st.succCnt || st.waitCheckCnt)) return true;
		}
		return false;
	},

	_syncCalData: function () {
		let days = this.data.days;
		let multiDoDay = dataHelper.getArrByKey(days, 'day');
		this.setData({ multiDoDay });
	},

	_getMonthDays: function (year, month) {
		let cnt = new Date(year, month, 0).getDate();
		let now = timeHelper.time('Y-M-D');
		let arr = [];
		for (let d = 1; d <= cnt; d++) {
			let mm = month < 10 ? '0' + month : '' + month;
			let dd = d < 10 ? '0' + d : '' + d;
			let full = year + '-' + mm + '-' + dd;
			if (full >= now) arr.push(full);
		}
		return arr;
	},

	_mergeDays: function (newDayStrs) {
		let days = this.data.days;
		let existMap = {};
		for (let j = 0; j < days.length; j++) {
			existMap[days[j].day] = days[j];
		}
		for (let i = 0; i < newDayStrs.length; i++) {
			let ds = newDayStrs[i];
			if (existMap[ds]) continue;
			let dayDesc = timeHelper.fmtDateCHN(ds) + ' (' + timeHelper.week(ds) + ')';
			let times = [AdminMeetBiz.getNewTimeNode(ds)];
			days.push({ day: ds, dayDesc, times });
		}
		days.sort(function (a, b) { return a.day < b.day ? -1 : a.day > b.day ? 1 : 0; });
		this.setData({ days });
		this._syncCalData();
	},

	bindSelectMonth: function () {
		let { calYear, calMonth } = this.data;
		let arr = this._getMonthDays(calYear, calMonth);
		if (arr.length === 0) return pageHelper.showNoneToast('该月无可选日期');
		this._mergeDays(arr);
		pageHelper.showNoneToast('已选中 ' + calMonth + '月 ' + arr.length + ' 天');
	},

	bindSelectYear: function () {
		let { calYear } = this.data;
		let all = [];
		for (let m = 1; m <= 12; m++) {
			all = all.concat(this._getMonthDays(calYear, m));
		}
		if (all.length === 0) return pageHelper.showNoneToast('该年无可选日期');
		let callback = () => {
			this._mergeDays(all);
			pageHelper.showNoneToast('已选中 ' + calYear + '年 ' + all.length + ' 天');
		};
		pageHelper.showConfirm('确认选中 ' + calYear + ' 年剩余全部 ' + all.length + ' 天？', callback);
	},

	bindClearDays: function () {
		let hasJoinDays = this.data.hasJoinDays;
		if (hasJoinDays.length > 0) {
			let keep = this.data.days.filter(function (d) { return hasJoinDays.indexOf(d.day) >= 0; });
			let callback = () => {
				this.setData({ days: keep });
				this._syncCalData();
			};
			pageHelper.showConfirm('将清除所有无预约的日期（有预约的 ' + keep.length + ' 天将保留），确认？', callback);
		} else {
			let callback = () => {
				this.setData({ days: [] });
				this._syncCalData();
			};
			pageHelper.showConfirm('确认清空所有已选日期？', callback);
		}
	},

	bindCalMonthChange: function (e) {
		let year = e.detail.year || this.data.calYear;
		let month = e.detail.month || this.data.calMonth;
		this.setData({ calYear: year, calMonth: month });
	},

	bindTimeAddTap: function (e) {
		let idx = pageHelper.dataset(e, 'idx');
		let days = this.data.days;
		if (days[idx].times.length >= 20) return pageHelper.showModal('最多可以添加20个时段');
		days[idx].times.push(AdminMeetBiz.getNewTimeNode(days[idx].day));
		this.setData({ days });
	},

	bindCancelMeetJoinCmpt: async function (e) {
		let curIdx = this.data.curIdx;
		let curTimesIdx = this.data.curTimesIdx;
		let days = this.data.days;
		try {
			let parent = pageHelper.getPrevPage(2);
			if (!parent) return;
			let params = {
				reason: this.data.formReason,
				meetId: parent.data.id,
				timeMark: days[curIdx].times[curTimesIdx].mark
			};
			await cloudHelper.callCloudSumbit('admin/study_cancel_time_join', params, { title: '预约记录取消中' }).then(res => {
				let callback = () => {
					days[curIdx].times.splice(curTimesIdx, 1);
					this.setData({ days, cancelModalShow: false, formReason: '' });
					this._setHasJoinDays();
				};
				pageHelper.showSuccToast('取消成功', 1500, callback);
			});
		} catch (err) {
			console.log(err);
		}
	},

	bindTimeDelTap: function (e) {
		let idx = pageHelper.dataset(e, 'idx');
		let timesIdx = pageHelper.dataset(e, 'timesidx');
		let days = this.data.days;
		let node = days[idx].times[timesIdx];

		if (node.stat.succCnt || node.stat.waitCheckCnt) {
			let callback = async () => {
				this.setData({ formReason: '', curIdx: idx, curTimesIdx: timesIdx, cancelModalShow: true });
			};
			pageHelper.showConfirm('该时段已有「' + (node.stat.succCnt + node.stat.waitCheckCnt) + '人」预约/预约待审核，若选择删除则将取消所有预约，请仔细确认！', callback);
		} else {
			let callback = () => {
				days[idx].times.splice(timesIdx, 1);
				this.setData({ days });
			};
			pageHelper.showConfirm('是否要删除该时间段？', callback);
		}
	},

	bindTimeStatusSwitch: function (e) {
		let idx = pageHelper.dataset(e, 'idx');
		let timesIdx = pageHelper.dataset(e, 'timesidx');
		let days = this.data.days;
		let status = days[idx].times[timesIdx].status;

		if (status == 0) {
			days[idx].times[timesIdx].status = 1;
			this.setData({ days });
		} else {
			let yes = () => {
				days[idx].times[timesIdx].status = 0;
				this.setData({ days });
			};
			pageHelper.showConfirm('是否要停止该时间段的预约？停止后，已有预约记录仍将保留', yes);
		}
	},

	bindDaysTimeStartCmpt: function (e) {
		let start = e.detail.join(':');
		let idx = pageHelper.dataset(e, 'idx');
		let timesIdx = pageHelper.dataset(e, 'timesidx');
		let days = this.data.days;
		let end = days[idx].times[timesIdx].end;
		if (start >= end) return pageHelper.showModal('开始时间不能大于等于结束时间');
		days[idx].times[timesIdx].start = start;
		this.setData({ days });
	},

	bindDaysTimeEndCmpt: function (e) {
		let end = e.detail.join(':');
		let idx = pageHelper.dataset(e, 'idx');
		let timesIdx = pageHelper.dataset(e, 'timesidx');
		let days = this.data.days;
		let start = days[idx].times[timesIdx].start;
		if (start >= end) return pageHelper.showModal('开始时间不能大于等于结束时间');
		days[idx].times[timesIdx].end = end;
		this.setData({ days });
	},

	switchModel: function (e) {
		pageHelper.switchModel(this, e, 'bool');
	},

	bindSaveTempCmpt: async function (e) {
		try {
			let name = this.data.formTempName;
			if (name.length <= 0) return pageHelper.showNoneToast('请填写模板名称');
			if (name.length > 20) return pageHelper.showNoneToast('模板名称不能超过20个字');
			let days = this.data.days;
			let times = days[this.data.curIdx].times;
			if (times.length <= 0) return pageHelper.showNoneToast('至少需要包含一个时段');
			let temps = [];
			for (let k in times) {
				temps.push({ start: times[k].start, end: times[k].end, isLimit: times[k].isLimit, limit: times[k].limit });
			}
			await cloudHelper.callCloudSumbit('admin/temp_insert', { name, times: temps }, { title: '模板保存中' }).then(res => {
				pageHelper.showSuccToast('保存成功');
				this.setData({ saveTempModalShow: false, formTempName: '' });
			});
		} catch (err) {
			console.log(err);
		}
	},

	bindTimeLimitSetCmpt: function (e) {
		let days = this.data.days;
		let idx = this.data.curIdx;
		let timesIdx = this.data.curTimesIdx;

		if (this.data.curTimesIdx == -1) {
			for (let k in days[idx].times) {
				days[idx].times[k].isLimit = this.data.curTimeIsLimit;
				days[idx].times[k].limit = this.data.curTimeLimit;
			}
		} else {
			let node = days[idx].times[timesIdx];
			node.isLimit = this.data.curTimeIsLimit;
			node.limit = this.data.curTimeLimit;
			days[idx].times[timesIdx] = node;
		}
		this.setData({ days, curTimeLimitModalShow: false });
	},

	bindShowTimeLimitModalTap: function (e) {
		let curIdx = pageHelper.dataset(e, 'idx');
		let curTimesIdx = pageHelper.dataset(e, 'timesidx');
		let days = this.data.days;

		if (curTimesIdx == -1) {
			this.setData({ curIdx, curTimesIdx: -1, curTimeIsLimit: false, curTimeLimit: 50, curTimeLimitModalShow: true });
		} else {
			let node = days[curIdx].times[curTimesIdx];
			this.setData({ curIdx, curTimesIdx, curTimeIsLimit: node.isLimit, curTimeLimit: node.limit, curTimeLimitModalShow: true });
		}
	},

	_selectTemp: function (e) {
		let curIdx = pageHelper.dataset(e, 'idx');
		if (this._checkHasJoinCnt(this.data.days[curIdx].times)) {
			return pageHelper.showModal('该日已有用户预约/预约待审核，不能选用模板。请先删除有预约的时段');
		}
		this.setData({ curIdx });
		wx.navigateTo({ url: '../../meet/temp/admin_temp_select' });
	},

	url: function (e) {
		pageHelper.url(e, this);
	},

	_saveTempModal: function (e) {
		let curIdx = pageHelper.dataset(e, 'idx');
		let days = this.data.days;
		if (days[curIdx].times.length <= 0) return pageHelper.showModal('该日期下没有设置时段，无法保存为模板');
		this.setData({ saveTempModalShow: true, curIdx });
	},

	_copyDaySetToAll: function (e) {
		let curIdx = pageHelper.dataset(e, 'idx');
		let days = this.data.days;
		let day = days[curIdx].day;
		let temps = days[curIdx].times;

		let callback = () => {
			for (let k in days) {
				if (this._checkHasJoinCnt(days[k].times)) continue;
				let times = [];
				for (let j in temps) {
					let node = AdminMeetBiz.getNewTimeNode(days[k].day);
					node.start = temps[j].start;
					node.end = temps[j].end;
					node.limit = temps[j].limit;
					node.isLimit = temps[j].isLimit;
					times.push(node);
				}
				days[k].times = times;
			}
			this.setData({ days });
		};
		pageHelper.showConfirm('确认将「' + day + '」下的时段设置复制到其他日期下吗? (已有预约记录的日期不会被修改)', callback);
	},

	bindDaySetTap: async function (e) {
		wx.showActionSheet({
			itemList: ['选用模板配置', '保存为模板', '删除该日期', '复制到所有日期'],
			success: async res => {
				if (res.tapIndex == 0) this._selectTemp(e);
				if (res.tapIndex == 1) this._saveTempModal(e);
				if (res.tapIndex == 2) {
					let curIdx = pageHelper.dataset(e, 'idx');
					if (this._checkHasJoinCnt(this.data.days[curIdx].times)) {
						return pageHelper.showModal('该日已有用户预约/预约待审核，不能直接删除');
					}
					let callback = () => {
						let days = this.data.days;
						days.splice(curIdx, 1);
						this.setData({ days });
						this._syncCalData();
					};
					pageHelper.showConfirm('确认删除该日期吗?', callback);
				}
				if (res.tapIndex == 3) this._copyDaySetToAll(e);
			}
		});
	},

	bindTimeSetTap: async function (e) {
		wx.showActionSheet({
			itemList: ['复制到所有日期', '选用模板配置', '保存为模板'],
			success: async res => {
				if (res.tapIndex == 0) this._copyDaySetToAll(e);
				if (res.tapIndex == 1) this._selectTemp(e);
				if (res.tapIndex == 2) this._saveTempModal(e);
			}
		});
	},

	bindDataCalendarClickCmpt: function (e) {
		let clickDays = e.detail.days;
		if (!clickDays) return;
		let days = this.data.days;
		let retDays = [];

		for (let k in clickDays) {
			let dayExist = false;
			for (let j in days) {
				if (days[j].day == clickDays[k]) {
					retDays.push(days[j]);
					dayExist = true;
					break;
				}
			}
			if (!dayExist) {
				let dayDesc = timeHelper.fmtDateCHN(clickDays[k]) + ' (' + timeHelper.week(clickDays[k]) + ')';
				let times = [AdminMeetBiz.getNewTimeNode(clickDays[k])];
				retDays.push({ day: clickDays[k], dayDesc, times });
			}
		}
		this.setData({ days: retDays });
	},

	onPageScroll: function (e) {
		this.setData({ topShow: e.scrollTop > 100 });
	},

	bindClearReasonTap: function () {
		this.setData({ formReason: '' });
	},

	bindTopTap: function () {
		wx.pageScrollTo({ scrollTop: 0 });
	},

	bindSaveTap: function () {
		let parent = pageHelper.getPrevPage(2);
		if (!parent) return pageHelper.showNoneToast('前序页面不存在');

		let days = this.data.days;
		let getDays = [];
		if (!setting.MEET_CAN_NULL_TIME) {
			for (let k in days) {
				if (days[k].times.length > 0) getDays.push(days[k]);
			}
		} else {
			getDays = days;
		}

		let formDaysSet = this.data.lastHasDays.concat(getDays);
		parent.setData({ formDaysSet });
		wx.navigateBack({ delta: 0 });
	}
});
