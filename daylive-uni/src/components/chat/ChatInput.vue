<template>
	<view class="cin">
		<view class="cin__bar">
			<view class="cin__tool" @tap="$emit('voice')">
				<image class="cin__icon" src="/static/icons/icon-mic.png" mode="aspectFit" />
			</view>
			<view class="cin__field">
				<input class="cin__input" :value="value" :placeholder="placeholder" placeholder-class="cin__ph"
					confirm-type="send" :disabled="disabled" :adjust-position="true" @input="onInput"
					@confirm="onSend" />
			</view>
			<view v-if="typing" class="cin__stop" @tap="$emit('stop')">
				<view class="cin__stop-dot"></view>
				<text class="cin__stop-t">停止</text>
			</view>
			<view v-else-if="value" class="dl-fab" @tap="onSend">
				<image class="cin__send" src="/static/icons/icon-send-w.png" mode="aspectFit" />
			</view>
			<view v-else class="cin__tool cin__tool--last" @tap="$emit('image')">
				<image class="cin__icon" src="/static/icons/icon-image.png" mode="aspectFit" />
			</view>
		</view>
	</view>
</template>

<script>
	/**
	 * 对话输入栏：语音 / 文本 / 图片 / 发送
	 * 输入为空时右侧显示选图入口，有内容时切换为暖黄发送键
	 */
	export default {
		name: 'ChatInput',
		props: {
			value: { type: String, default: '' },
			placeholder: { type: String, default: '和我聊聊吧…' },
			disabled: { type: Boolean, default: false },
			typing: { type: Boolean, default: false } // 生成中：右侧切换为「停止」
		},
		emits: ['input', 'send', 'voice', 'image', 'stop'],
		methods: {
			onInput(e) {
				this.$emit('input', e.detail.value)
			},
			onSend() {
				if (this.disabled) return
				const text = (this.value || '').trim()
				if (!text) return
				this.$emit('send', text)
			}
		}
	}
</script>
<style src="./ChatInput.scss" lang="scss" scoped></style>
