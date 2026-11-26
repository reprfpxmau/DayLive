<template>
	<!-- 回收站：展示已删除的日记，支持恢复 / 永久删除 / 清空回收站 -->
	<view class="dl-page recycle">
		<view class="dl-pad">
			<!-- 顶部提示卡 -->
			<view class="rtip rise">
				<view class="dl-tile dl-tile--plain rtip__tile">
					<image class="dl-tile__img" src="/static/icons/icon-trash.png" mode="aspectFit" />
				</view>
				<text class="rtip__t">回收站中的日记会保留 30 天，到期后自动永久删除</text>
			</view>

			<view v-if="loading && !items.length" class="rstate">
				<text class="rstate__t">加载中…</text>
			</view>

			<template v-else-if="items.length">
				<view v-for="(it, i) in items" :key="it.id" class="ritem rise" :class="`rise-${i + 1}`">
					<DiaryCard :date="it.date" :title="it.title" :summary="it.summary" :mood-id="it.moodId"
						@tap="onCard" />
					<view class="ritem__ops">
						<view class="dl-btn dl-btn--ghost ritem__restore" @tap="restore(it)">
							<text>恢复</text>
						</view>
						<view class="ritem__del" @tap="remove(it)">
							<text>永久删除</text>
						</view>
					</view>
				</view>

				<view v-if="items.length < total" class="dl-btn dl-btn--ghost rmore" @tap="loadMore">
					<text>{{ loading ? '加载中…' : '加载更多' }}</text>
				</view>

				<view class="dl-btn dl-btn--ghost rclear" @tap="clearAll">
					<text>清空回收站</text>
				</view>
			</template>

			<EmptyState v-else title="回收站是空的" desc="删除的日记会先放到这里" action-text="看看日记"
				@action="goDiary" />
		</view>
	</view>
</template>

<script>
	import DiaryCard from '@/components/diary/DiaryCard.vue'
	import EmptyState from '@/components/common/EmptyState.vue'
	import { moodIdOf } from '@/config/constants.js'
	import { useUserStore } from '@/store/modules/user'
	import * as diaryApi from '@/api/diary'

	const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

	/** 后端 Diary（回收站列表）→ 卡片模型 */
	function toModel(d) {
		const belong = String(d.belongDate || d.diaryDate || '')
		const dt = new Date(`${belong}T00:00:00`)
		const valid = !isNaN(dt.getTime())
		const thisYear = new Date().getFullYear()
		const head = valid && dt.getFullYear() === thisYear ? '' : valid ? `${dt.getFullYear()}年` : ''
		return {
			id: d.id,
			date: valid ? `${head}${dt.getMonth() + 1}月${dt.getDate()}日 ${WEEK[dt.getDay()]}` : '',
			title: d.title || '未命名日记',
			// 回收站列表只返回 content 前 40 字
			summary: d.content || '',
			moodId: moodIdOf(d.mood)
		}
	}

	export default {
		components: { DiaryCard, EmptyState },
		data() {
			return {
				items: [],
				pageNum: 1,
				pageSize: 20,
				total: 0,
				loading: false,
				acting: false
			}
		},
		onShow() {
			this.load(true)
		},
		methods: {
			/** 拉回收站列表：GET /api/diaries/recycle */
			async load(reset) {
				if (!useUserStore().isLogin) return
				if (this.loading) return
				if (reset) this.pageNum = 1
				this.loading = true
				try {
					const data = await diaryApi.getRecycle({ pageNum: this.pageNum, pageSize: this.pageSize })
					const list = ((data && data.list) || []).map(toModel)
					this.total = (data && data.total) || 0
					if (reset) {
						this.items = list
					} else {
						const ids = {}
						this.items.forEach((x) => {
							ids[x.id] = true
						})
						list.forEach((x) => {
							if (!ids[x.id]) this.items.push(x)
						})
					}
				} catch (e) {
					if (reset) {
						this.items = []
						this.total = 0
					}
					uni.showToast({ title: (e && e.message) || '回收站加载失败', icon: 'none' })
				} finally {
					this.loading = false
				}
			},
			loadMore() {
				if (this.loading || this.items.length >= this.total) return
				this.pageNum += 1
				this.load(false)
			},
			onCard() {
				uni.showToast({ title: '恢复后即可查看详情', icon: 'none' })
			},
			/** 恢复：POST /api/diaries/{id}/restore */
			restore(it) {
				if (this.acting) return
				this.acting = true
				uni.showLoading({ title: '恢复中', mask: true })
				diaryApi
					.restore(it.id)
					.then(() => {
						uni.hideLoading()
						this.items = this.items.filter((x) => x.id !== it.id)
						this.total = Math.max(0, this.total - 1)
						uni.showToast({ title: '已恢复到日记列表', icon: 'none' })
					})
					.catch((e) => {
						uni.hideLoading()
						uni.showToast({ title: (e && e.message) || '恢复失败，请稍后重试', icon: 'none' })
					})
					.finally(() => {
						this.acting = false
					})
			},
			/** 永久删除：DELETE /api/diaries/{id}/permanent */
			remove(it) {
				if (this.acting) return
				uni.showModal({
					title: '永久删除',
					content: '永久删除后不可恢复，确认删除这篇日记吗？',
					confirmText: '删除',
					confirmColor: '#C86B5A',
					success: (res) => {
						if (!res.confirm) return
						this.acting = true
						uni.showLoading({ title: '删除中', mask: true })
						diaryApi
							.removePermanent(it.id)
							.then(() => {
								uni.hideLoading()
								this.items = this.items.filter((x) => x.id !== it.id)
								this.total = Math.max(0, this.total - 1)
								uni.showToast({ title: '已永久删除', icon: 'none' })
							})
							.catch((e) => {
								uni.hideLoading()
								uni.showToast({ title: (e && e.message) || '删除失败，请稍后重试', icon: 'none' })
							})
							.finally(() => {
								this.acting = false
							})
					}
				})
			},
			/** 清空：逐条永久删除（后端无批量接口） */
			clearAll() {
				if (this.acting || !this.items.length) return
				uni.showModal({
					title: '清空回收站',
					content: '将永久删除回收站中的全部日记，且不可恢复。',
					confirmText: '清空',
					confirmColor: '#C86B5A',
					success: async (res) => {
						if (!res.confirm) return
						this.acting = true
						uni.showLoading({ title: '清空中', mask: true })
						let failed = 0
						for (const it of this.items.slice()) {
							try {
								await diaryApi.removePermanent(it.id)
								this.items = this.items.filter((x) => x.id !== it.id)
								this.total = Math.max(0, this.total - 1)
							} catch (e) {
								failed += 1
							}
						}
						uni.hideLoading()
						this.acting = false
						if (failed) {
							uni.showToast({ title: `有 ${failed} 篇未能删除，请稍后重试`, icon: 'none' })
						} else {
							uni.showToast({ title: '回收站已清空', icon: 'none' })
						}
					}
				})
			},
			goDiary() {
				uni.switchTab({ url: '/pages/diary/index' })
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
