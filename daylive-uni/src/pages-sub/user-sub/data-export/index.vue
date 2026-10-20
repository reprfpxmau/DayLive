<template>
	<!-- 数据导出：一键导出全部个人数据（PIPL 可携带权），并展示导出记录 -->
	<view class="dl-page exp">
		<view class="dl-pad">
			<view class="hero rise">
				<image class="hero__img" src="/static/images/mascot.png" mode="aspectFit" />
			</view>

			<text class="exp__title rise rise-1">导出全部个人数据</text>
			<text class="exp__desc rise rise-2">我们将为您导出与账号相关的所有数据，包括聊天记录、日记、心情分析、记忆等。文件将以加密形式提供，确保您的隐私安全。</text>

			<view class="dl-btn dl-btn--block dl-btn--primary start rise rise-3" @tap="startExport">
				<text>{{ exporting ? '导出中…' : '开始导出' }}</text>
			</view>

			<SectionHeader title="导出记录" />
			<view class="dl-card rec rise rise-4" @tap="openRecord">
				<view class="rec__head">
					<view class="dl-tile rec__tile">
						<image class="dl-tile__img" src="/static/icons/icon-export.png" mode="aspectFit" />
					</view>
					<view class="rec__txt">
						<text class="rec__name">{{ record.name }}</text>
						<text class="rec__state">{{ record.state }}</text>
					</view>
					<image class="rec__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
				</view>
				<view v-if="record.percent != null" class="rec__bar">
					<view class="rec__fill" :style="{ width: record.percent + '%' }"></view>
				</view>
				<view class="rec__foot">
					<text class="rec__tip">{{ record.tip }}</text>
					<text class="rec__time">{{ record.time }}</text>
				</view>
			</view>

			<view class="note">
				<text class="note__t">导出文件 7 天内有效，逾期将自动删除，请及时下载</text>
			</view>
		</view>
	</view>
</template>

<script>
	import SectionHeader from '@/components/common/SectionHeader.vue'
	import * as userApi from '@/api/user'

	export default {
		components: { SectionHeader },
		data() {
			return {
				exporting: false,
				timer: null,
				record: {
					taskId: '',
					name: '个人数据包',
					state: '暂无导出记录',
					tip: '点击「开始导出」生成',
					time: '',
					percent: null
				}
			}
		},
		onUnload() {
			if (this.timer) clearInterval(this.timer)
		},
		methods: {
			async startExport() {
				if (this.exporting) return
				this.exporting = true
				this.record = Object.assign({}, this.record, {
					state: '正在生成导出文件…',
					tip: '预计还需几分钟，请勿关闭页面',
					percent: 0
				})
				try {
					const res = await userApi.requestDataExport()
					const taskId = res && (res.taskId || res.id)
					if (!taskId) throw new Error('导出任务创建失败')
					this.record.taskId = taskId
					this.poll(taskId)
				} catch (e) {
					this.exporting = false
					this.record = Object.assign({}, this.record, {
						state: '导出失败',
						tip: '请稍后重试',
						percent: null
					})
					uni.showToast({ title: (e && e.message) || '导出失败，请稍后重试', icon: 'none' })
				}
			},
			/** 轮询导出任务：生成中显示进度，完成后跳导出结果页 */
			poll(taskId) {
				if (this.timer) clearInterval(this.timer)
				this.timer = setInterval(async () => {
					try {
						const res = await userApi.getDataExport(taskId)
						if (!res) return
						const status = res.status || res.state
						const percent = typeof res.progress === 'number' ? res.progress : this.record.percent
						if (status === 'done' || status === 'success' || status === 'completed') {
							clearInterval(this.timer)
							this.timer = null
							this.exporting = false
							this.record = Object.assign({}, this.record, {
								state: '导出完成',
								tip: '点击查看导出结果',
								percent: 100,
								time: res.finishAt || res.createAt || this.now()
							})
							this.openRecord(res)
							return
						}
						if (status === 'failed' || status === 'error') {
							clearInterval(this.timer)
							this.timer = null
							this.exporting = false
							this.record = Object.assign({}, this.record, { state: '导出失败', tip: '请稍后重试', percent: null })
							return
						}
						this.record.percent = percent
					} catch (e) {
						/* 轮询失败不打断，等下一次 */
					}
				}, 3000)
			},
			openRecord(task) {
				if (!this.record.taskId) return
				const id = this.record.taskId
				const q = task ? encodeURIComponent(JSON.stringify(task)) : ''
				uni.navigateTo({ url: `/pages-sub/user-sub/data-export-result/index?taskId=${id}&data=${q}` })
			},
			now() {
				const d = new Date()
				const p = (n) => (n < 10 ? '0' + n : '' + n)
				return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
