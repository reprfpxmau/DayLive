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

			<template v-if="items.length">
				<view v-for="(it, i) in items" :key="it.id" class="ritem rise" :class="`rise-${i + 1}`">
					<DiaryCard :date="it.date" :title="it.title" :summary="it.summary" :mood-id="it.moodId"
						:tags="it.tags" :image="it.image" @tap="onCard" />
					<view class="ritem__ops">
						<view class="dl-btn dl-btn--ghost ritem__restore" @tap="restore(it)">
							<text>恢复</text>
						</view>
						<view class="ritem__del" @tap="remove(it)">
							<text>永久删除</text>
						</view>
					</view>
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

	export default {
		components: { DiaryCard, EmptyState },
		data() {
			return {
				items: [
					{
						id: 102,
						date: '9月14日 周日',
						title: '下雨天的散步',
						summary: '撑着伞沿着河边慢慢走，雨点落在伞面上像细碎的鼓点，心也跟着安静下来。',
						moodId: 'calm',
						tags: ['情绪', '运动'],
						image: '/static/images/diary-trip.png'
					},
					{
						id: 101,
						date: '9月11日 周四',
						title: '加班的夜晚',
						summary: '晚上十点才收工，地铁里空空的。回家泡了面，觉得今天的自己也很努力。',
						moodId: 'tired',
						tags: ['工作'],
						image: '/static/images/diary-work.png'
					}
				]
			}
		},
		methods: {
			onCard() {
				uni.showToast({ title: '恢复后即可查看详情', icon: 'none' })
			},
			restore(it) {
				this.items = this.items.filter((x) => x.id !== it.id)
				uni.showToast({ title: '已恢复到日记列表', icon: 'none' })
			},
			remove(it) {
				uni.showModal({
					title: '永久删除',
					content: '永久删除后不可恢复，确认删除这篇日记吗？',
					confirmText: '删除',
					confirmColor: '#C86B5A',
					success: (res) => {
						if (res.confirm) {
							this.items = this.items.filter((x) => x.id !== it.id)
							uni.showToast({ title: '已永久删除', icon: 'none' })
						}
					}
				})
			},
			clearAll() {
				uni.showModal({
					title: '清空回收站',
					content: '将永久删除回收站中的全部日记，且不可恢复。',
					confirmText: '清空',
					confirmColor: '#C86B5A',
					success: (res) => {
						if (res.confirm) {
							this.items = []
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
