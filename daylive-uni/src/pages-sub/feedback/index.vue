<template>
	<!-- 意见反馈：选择反馈类型、填写描述与联系方式、上传截图并提交 -->
	<view class="dl-page">
		<view class="dl-pad">
			<!-- 反馈类型 -->
			<SectionHeader title="反馈类型" />
			<view class="chips rise">
				<view v-for="c in cats" :key="c" class="dl-chip chips__item"
					:class="{ 'dl-chip--active': c === cat }" @tap="cat = c">
					<text>{{ c }}</text>
				</view>
			</view>

			<!-- 描述 -->
			<view class="dl-card area rise rise-1">
				<textarea class="area__input" v-model="desc" maxlength="200"
					placeholder="请描述你遇到的问题或建议，我们会尽快处理…" placeholder-class="area__ph" />
				<text class="area__count">{{ desc.length }}/200</text>
			</view>

			<!-- 联系方式 -->
			<view class="dl-card contact rise rise-2">
				<text class="contact__label">联系方式</text>
				<input class="contact__input" v-model="contact" placeholder="微信 / 邮箱（选填）" placeholder-class="contact__ph" />
			</view>

			<!-- 上传截图 -->
			<SectionHeader title="上传截图" />
			<view class="shots rise rise-3">
				<view class="shots__cell">
					<image class="shots__img" src="/static/images/diary-movie.png" mode="aspectFill" />
				</view>
				<view class="shots__cell">
					<image class="shots__img" src="/static/images/diary-trip.png" mode="aspectFill" />
				</view>
				<view class="shots__cell shots__cell--add" @tap="addShot">
					<image class="shots__add" src="/static/icons/icon-plus.png" mode="aspectFit" />
				</view>
			</view>

			<!-- 提交 -->
			<view class="submit rise rise-4">
				<view class="dl-btn dl-btn--block" :class="desc ? 'dl-btn--primary' : 'dl-btn--disabled'" @tap="submit">
					<text>提交反馈</text>
				</view>
			</view>

			<!-- 客服 -->
			<view class="dl-card dl-card--warm cs rise rise-5">
				<view class="cs__txt">
					<text class="cs__title">需要人工客服？</text>
					<text class="cs__sub">工作日 9:00-18:00，微信客服在线</text>
					<view class="cs__btnwrap">
						<button class="cs__btn" open-type="contact">联系客服</button>
					</view>
				</view>
				<CloudMascot :size="160" />
			</view>
		</view>
	</view>
</template>

<script>
	import SectionHeader from '@/components/common/SectionHeader.vue'
	import CloudMascot from '@/components/common/CloudMascot.vue'

	export default {
		components: { SectionHeader, CloudMascot },
		data() {
			return {
				cats: ['功能建议', '内容问题', '账号问题', '其他'],
				cat: '功能建议',
				desc: '',
				contact: ''
			}
		},
		methods: {
			addShot() {
				uni.showToast({ title: '选择截图', icon: 'none' })
			},
			submit() {
				if (!this.desc) {
					uni.showToast({ title: '请先填写描述', icon: 'none' })
					return
				}
				uni.showToast({ title: '反馈已提交，感谢你', icon: 'success' })
				setTimeout(() => uni.navigateBack(), 900)
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
