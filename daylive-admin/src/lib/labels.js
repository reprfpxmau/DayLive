export const sourceLabel = {
  ai_output: 'AI 输出复审',
  media_check: '图片异步审核',
  user_report: '用户举报',
  manual: '人工抽检'
}

export const bizLabel = {
  chat_message: '对话消息',
  diary: '日记',
  diary_event: '日记事件',
  nickname: '昵称',
  avatar: '头像',
  memory: '长期记忆',
  user: '账号',
  admin_user: '后台账号',
  content_audit_task: '审核工单',
  ai_config: '运行配置',
  export_task: '导出任务',
  subscribe_record: '订阅记录'
}

export const actionLabel = {
  login: '登录',
  logout: '登出',
  create: '新建',
  update: '修改',
  delete: '删除',
  audit_pass: '审核通过',
  audit_block: '审核驳回',
  ban_user: '封禁用户',
  unban_user: '解封用户',
  config_change: '配置变更',
  quota_adjust: '配额调整',
  data_export: '数据导出'
}

export const riskMeta = {
  1: { text: '低风险', tone: 'olive' },
  2: { text: '中风险', tone: 'gold' },
  3: { text: '高风险', tone: 'red' }
}

export const taskStatusMeta = {
  0: { text: '待处理', tone: 'red' },
  1: { text: '处理中', tone: 'gold' },
  2: { text: '已处理', tone: 'olive' },
  3: { text: '已忽略', tone: 'ink' }
}

export const actionTone = {
  login: 'ink',
  logout: 'ink',
  create: 'blue',
  update: 'gold',
  delete: 'red',
  audit_pass: 'olive',
  audit_block: 'red',
  ban_user: 'red',
  unban_user: 'olive',
  config_change: 'gold',
  quota_adjust: 'blue',
  data_export: 'blue'
}
