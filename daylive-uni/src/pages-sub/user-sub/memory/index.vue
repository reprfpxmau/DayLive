<template>
	<!-- 记忆管理：展示 AI 长期记住的信息，支持分类筛选、编辑与删除 -->
	<view class="dl-page">
		<view class="dl-pad">
			<!-- 顶部说明 + 手动添加 -->
			<view class="top rise">
				<text class="top__tip">AI 会记住这些信息，用于更懂你；可随时修改或删除</text>
				<view class="dl-chip dl-chip--active top__add" @tap="onAdd">
					<image class="top__add-icon" src="/static/icons/icon-plus.png" mode="aspectFit" />
					<text>添加</text>
				</view>
			</view>

			<!-- 分类筛选 -->
			<scroll-view class="cats" scroll-x>
				<view class="cats__inner">
					<view v-for="c in cats" :key="c.id" class="dl-chip cats__chip"
						:class="{ 'dl-chip--active': c.id === activeCat }" @tap="pickCat(c)">
						<text>{{ c.name }}</text>
					</view>
				</view>
			</scroll-view>

			<!-- 记忆列表 -->
			<view v-if="filtered.length" class="list">
				<view v-for="(m, i) in filtered" :key="m.id" class="dl-card mem rise" :class="`rise-${(i % 6) + 1}`">
					<view class="mem__head">
						<view class="dl-tile mem__tile">
							<image class="dl-tile__img" src="/static/icons/icon-memory.png" mode="aspectFit" />
						</view>
						<view class="mem__main">
							<text class="mem__title">{{ m.title }}</text>
							<text class="mem__desc">{{ m.desc }}</text>
						</view>
						<view class="mem__ops">
							<view class="mem__op" @tap.stop="onEdit(m)">
								<image class="mem__op-icon" src="/static/icons/icon-edit.png" mode="aspectFit" />
							</view>
							<view class="mem__op" @tap.stop="onDelete(m)">
								<image class="mem__op-icon" src="/static/icons/icon-trash.png" mode="aspectFit" />
							</view>
						</view>
					</view>
					<view class="mem__foot">
						<text class="mem__date">{{ m.date }}</text>
						<view class="mem__tags">
							<EventTag v-for="t in m.tags" :key="t" :text="t" />
						</view>
					</view>
				</view>
			</view>
			<EmptyState v-else title="这里还空着" desc="和 AI 聊聊，它会慢慢记住你的生活" :mascot-size="180" />

			<view class="note">
				<text class="note__t">删除记忆后，AI 不会再在后续对话中使用它</text>
			</view>
		</view>
	</view>
</template>

<script>
	import EventTag from '@/components/diary/EventTag.vue'
	import EmptyState from '@/components/common/EmptyState.vue'

	export default {
		components: { EventTag, EmptyState },
		data() {
			return {
				// 分类：全部 + 生活 / 工作 / 情感 / 成长
				cats: [
					{ id: 'all', name: '全部' },
					{ id: 'life', name: '生活' },
					{ id: 'work', name: '工作' },
					{ id: 'emotion', name: '情感' },
					{ id: 'growth', name: '成长' }
				],
				activeCat: 'all',
				memories: [
					{ id: 1, cat: 'life', title: '和朋友一起吃饭', desc: '9月19日和朋友吃饭，聊了很多上学时的事', date: '2025-09-21', tags: ['朋友', '美食'] },
					{ id: 2, cat: 'work', title: '项目排期有点紧', desc: '最近项目排期被压缩，压力有点大，但还是想把事情一件件做完', date: '2025-09-19', tags: ['工作'] },
					{ id: 3, cat: 'emotion', title: '最近有点想家', desc: '周末给家里打了电话，听到妈妈的声音心里暖暖的', date: '2025-09-16', tags: ['家人', '情绪'] },
					{ id: 4, cat: 'growth', title: '坚持早睡第 7 天', desc: '开始调整作息，已经连续 7 天在 11 点前睡觉', date: '2025-09-14', tags: ['学习'] },
					{ id: 5, cat: 'life', title: '迷上做早餐', desc: '最近开始自己在家做早餐，煎蛋和吐司已经越来越熟练', date: '2025-09-11', tags: ['美食'] },
					{ id: 6, cat: 'growth', title: '读完一本关于情绪的书', desc: '读完了情绪管理的书，学会更温和地对待自己的坏心情', date: '2025-09-08', tags: ['学习', '情绪'] }
				]
			}
		},
		computed: {
			filtered() {
				if (this.activeCat === 'all') return this.memories
				return this.memories.filter(m => m.cat === this.activeCat)
			}
		},
		methods: {
			pickCat(c) {
				this.activeCat = c.id
			},
			onAdd() {
				uni.showModal({
					title: '添加记忆',
					content: '手动添加一条记忆',
					confirmText: '好的',
					confirmColor: '#E0B22E',
					showCancel: false
				})
			},
			onEdit(m) {
				uni.showToast({ title: '编辑记忆', icon: 'none' })
			},
			onDelete(m) {
				uni.showModal({
					title: '删除记忆',
					content: `确定要删除「${m.title}」吗？删除后 AI 不会再使用它。`,
					confirmText: '删除',
					confirmColor: '#D9534F',
					success: (res) => {
						if (res.confirm) {
							this.memories = this.memories.filter(it => it.id !== m.id)
							uni.showToast({ title: '已删除', icon: 'none' })
						}
					}
				})
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
