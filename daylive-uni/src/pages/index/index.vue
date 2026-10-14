<template>
	<view class="dl-page dl-tab-page">
		<NavBar align="left">
			<view class="hd">
				<text class="hd__hi">早上好</text>
				<text class="hd__sub">已经记录 18 天</text>
			</view>
			<template #right>
				<view class="hd__date">
					<text class="hd__date-t">9月21日 周日</text>
					<text class="hd__temp">晴 22°</text>
				</view>
			</template>
		</NavBar>

		<view class="dl-pad">
			<!-- 主标题：一句话把用户带进对话 -->
			<text class="ask rise">今天想和我聊些什么呢？</text>

			<!-- Hero：AI 助手的自我介绍 + 主要动作 -->
			<view class="hero rise rise-1">
				<view class="hero__txt">
					<text class="hero__desc">我是你的 AI 日记助手，我会倾听你的全部，从对话中帮你提取日记、记录下生活中的温暖。</text>
					<view class="hero__btn" @tap="goChat">
						<text class="hero__btn-t">开始聊天</text>
						<image class="hero__arrow" src="/static/icons/icon-chevron.png" mode="aspectFit" />
					</view>
				</view>
				<CloudMascot :size="200" />
			</view>

			<!-- 快捷入口 -->
			<view class="quick rise rise-2">
				<view v-for="q in shortcuts" :key="q.id" class="quick__item" @tap="onShortcut(q)">
					<view class="dl-tile">
						<image class="dl-tile__img" :src="q.icon" mode="aspectFit" />
					</view>
					<text class="quick__label">{{ q.label }}</text>
				</view>
			</view>

			<!-- 每日一句 -->
			<view class="quote rise rise-3" @tap="showQuote">
				<view class="quote__mark">
					<image class="quote__icon" src="/static/icons/icon-quote.png" mode="aspectFit" />
				</view>
				<text class="quote__text">{{ quote }}</text>
			</view>

			<!-- 最近的日记 -->
			<SectionHeader title="最近的日记" more="查看全部" @more="goDiary" />
			<DiaryCard v-for="(d, i) in recent" :key="d.id" class="rise" :class="`rise-${4 + i}`"
				:date="d.date" :title="d.title" :summary="d.summary" :mood-id="d.moodId" :tags="d.tags"
				:image="d.image" @tap="goDetail(d)" />

			<view class="foot">
				<text class="foot__t">每一次对话，都是一段珍贵的记忆</text>
			</view>
		</view>
	</view>
</template>

<script>
	import NavBar from '@/components/common/NavBar.vue'
	import CloudMascot from '@/components/common/CloudMascot.vue'
	import SectionHeader from '@/components/common/SectionHeader.vue'
	import DiaryCard from '@/components/diary/DiaryCard.vue'

	export default {
		components: { NavBar, CloudMascot, SectionHeader, DiaryCard },
		data() {
			return {
				shortcuts: [
					{ id: 'mood', label: '心情分布', icon: '/static/icons/icon-chart.png', url: '/pages-sub/user-sub/mood/index' },
					{ id: 'memory', label: '记忆管理', icon: '/static/icons/icon-memory.png', url: '/pages-sub/user-sub/memory/index' },
					{ id: 'calendar', label: '日记日历', icon: '/static/icons/icon-calendar.png', tab: '/pages/diary/index' },
					{ id: 'quote', label: '每日一句', icon: '/static/icons/icon-quote.png', action: 'quote' }
				],
				quote: '把日子过成自己喜欢的样子，慢慢来，也是在往前走。',
				recent: [
					{
						id: 3,
						date: '9月19日 周五',
						title: '和朋友一起吃饭',
						summary: '今天和大熊一起吃饭，聊了很多上学时候的事，回忆像糖一样甜。',
						moodId: 'happy',
						tags: ['朋友', '美食'],
						image: '/static/images/diary-dinner.png'
					},
					{
						id: 2,
						date: '9月17日 周三',
						title: '工作有些小压力',
						summary: '项目排期被压缩了，有点喘不过气，但还是决定把事情一件一件做完。',
						moodId: 'anxious',
						tags: ['工作'],
						image: '/static/images/diary-work.png'
					}
				]
			}
		},
		methods: {
			goChat() {
				uni.switchTab({ url: '/pages/chat/index' })
			},
			goDiary() {
				uni.switchTab({ url: '/pages/diary/index' })
			},
			goDetail(d) {
				uni.navigateTo({ url: `/pages-sub/diary-sub/diary-detail/index?id=${d.id}` })
			},
			onShortcut(q) {
				if (q.action === 'quote') return this.showQuote()
				if (q.tab) return uni.switchTab({ url: q.tab })
				uni.navigateTo({ url: q.url })
			},
			showQuote() {
				uni.showModal({
					title: '每日一句',
					content: this.quote,
					showCancel: false,
					confirmText: '收下',
					confirmColor: '#E0B22E'
				})
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
