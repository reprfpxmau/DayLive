<template>
	<!-- 日记详情：展示单篇 AI 日记（日期/天气 → 心情 → 标题 → 封面 → 正文 → 事件标签 → 原始对话入口） -->
	<view class="dl-page detail">
		<view class="dl-pad">
			<!-- 日期 / 天气 -->
			<view class="dhead rise">
				<text class="dhead__date">2025年9月21日 周日</text>
				<text class="dhead__weather">晴 22°</text>
			</view>

			<!-- 心情 -->
			<view class="dmood rise rise-1">
				<MoodTag size="md" mood-id="happy" />
			</view>

			<!-- 大标题 -->
			<text class="dtitle rise rise-2">和朋友一起吃饭</text>

			<!-- 封面图 -->
			<image class="dcover rise rise-3" src="/static/images/diary-dinner.png" mode="aspectFill" />

			<!-- 正文 + AI 标识 -->
			<view class="dbody rise rise-4">
				<view class="dl-tag dai">AI 生成</view>
				<text class="dbody__p">{{ content }}</text>
			</view>

			<!-- 事件标签 -->
			<view class="dtags rise rise-5">
				<EventTag v-for="t in tags" :key="t" :text="t" />
			</view>

			<!-- 查看原始对话 -->
			<view class="dl-card dsrc rise rise-6" @tap="onSource">
				<view class="dl-tile dsrc__tile">
					<image class="dl-tile__img" src="/static/icons/icon-quote.png" mode="aspectFit" />
				</view>
				<view class="dsrc__txt">
					<text class="dsrc__t">查看原始对话</text>
					<text class="dsrc__s">由 9月19日 的对话生成</text>
				</view>
				<image class="dsrc__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
			</view>
		</view>

		<!-- 底部固定操作栏 -->
		<view class="dfoot">
			<view class="dl-btn dl-btn--primary dfoot__main" @tap="onEdit">
				<image class="dfoot__icon" src="/static/icons/icon-edit.png" mode="aspectFit" />
				<text>编辑</text>
			</view>
			<view class="dl-btn dl-btn--ghost dfoot__sub" @tap="onShare">
				<image class="dfoot__icon" src="/static/icons/icon-share.png" mode="aspectFit" />
				<text>分享</text>
			</view>
			<view class="dl-btn dl-btn--ghost dfoot__sub dfoot__del" @tap="onDelete">
				<image class="dfoot__icon" src="/static/icons/icon-trash.png" mode="aspectFit" />
				<text>删除</text>
			</view>
		</view>
	</view>
</template>

<script>
	import MoodTag from '@/components/diary/MoodTag.vue'
	import EventTag from '@/components/diary/EventTag.vue'

	export default {
		components: { MoodTag, EventTag },
		data() {
			return {
				diaryId: '',
				tags: ['朋友', '美食', '开心'],
				content: '今天和大熊一起吃饭，聊了很多上学时候的事，那些回忆像糖一样甜。我们也聊到各自的计划，互相打气、互相鼓励，真诚的陪伴让我们的关系更紧密。希望以后还能有更多这样温暖的时光。'
			}
		},
		onLoad(options) {
			// 本项目仅使用 mock 数据，参数只做记录
			this.diaryId = options && options.id ? options.id : ''
		},
		methods: {
			onEdit() {
				uni.navigateTo({ url: `/pages-sub/diary-sub/diary-edit/index?id=${this.diaryId}` })
			},
			onShare() {
				uni.showToast({ title: '分享功能开发中', icon: 'none' })
			},
			onDelete() {
				uni.showModal({
					title: '删除日记',
					content: '删除后日记会先移入回收站，30 天内可以恢复。',
					confirmText: '删除',
					confirmColor: '#C86B5A',
					success: (res) => {
						if (res.confirm) {
							uni.showToast({ title: '已移入回收站', icon: 'none' })
							setTimeout(() => uni.navigateBack(), 600)
						}
					}
				})
			},
			onSource() {
				uni.showToast({ title: '该日记由 9月19日 的对话生成', icon: 'none' })
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
