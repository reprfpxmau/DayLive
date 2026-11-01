<template>
	<view class="msg" :class="isUser ? 'msg--user' : 'msg--ai'">
		<image v-if="!isUser" class="msg__avatar" src="/static/images/mascot-sm.png" mode="aspectFit" />
		<view class="msg__body">
			<view class="msg__bubble" :class="isUser ? 'msg__bubble--user' : 'msg__bubble--ai'">
				<text class="msg__text">{{ content }}</text>
				<view v-if="streaming" class="msg__dots">
					<view class="msg__dot"></view>
					<view class="msg__dot"></view>
					<view class="msg__dot"></view>
				</view>
			</view>
			<view class="msg__foot" :class="isUser ? 'msg__foot--right' : ''">
				<text v-if="!isUser" class="msg__aigc">AI 生成</text>
				<text v-if="excluded" class="msg__excluded">未计入日记</text>
				<text v-if="interrupted" class="msg__interrupted">已中断</text>
				<text class="msg__time">{{ time }}</text>
			</view>
		</view>
	</view>
</template>

<script>
	/**
	 * 对话气泡：AI（左，奶油卡片 + 小暖头像 + AI生成标识）/ 用户（右，暖黄气泡）
	 */
	export default {
		name: 'ChatMessage',
		props: {
			role: { type: String, default: 'ai' }, // ai | user
			content: { type: String, default: '' },
			time: { type: String, default: '' },
			streaming: { type: Boolean, default: false },
			excluded: { type: Boolean, default: false }, // 已标记「不进日记」
			interrupted: { type: Boolean, default: false } // 用户中途停止生成
		},
		computed: {
			isUser() {
				return this.role === 'user'
			}
		}
	}
</script>
<style src="./ChatMessage.scss" lang="scss" scoped></style>
