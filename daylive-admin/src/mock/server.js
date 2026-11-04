// Mock backend mirroring /admin-api/** from daylive-api-docs.md
// Swap to the real Spring backend by setting VITE_USE_MOCK=false.

import { sourceLabel, bizLabel, actionLabel } from '@/lib/labels'

const today = new Date('2026-11-04T09:20:00+08:00')

const pad = (n) => String(n).padStart(2, '0')

function stamp(dayOffset, hhmm) {
  const d = new Date(today)
  d.setDate(d.getDate() - dayOffset)
  const [h, m] = hhmm.split(':')
  d.setHours(Number(h), Number(m), 0, 0)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${hhmm}`
}

export const db = {
  users: [
    {
      id: 10001, nickname: '山茶与雾', avatar: '山', openidMasked: 'oX7k****9fQ2', phone: '138****2210',
      gender: 2, status: 1, aiDailyQuota: 50, diaryCount: 86, sessionCount: 312,
      lastLoginAt: stamp(0, '08:42'), createdAt: stamp(96, '21:10'), riskFlag: 0
    },
    {
      id: 10002, nickname: '凌晨四点半', avatar: '凌', openidMasked: 'oK3m****2vL8', phone: '139****8845',
      gender: 1, status: 1, aiDailyQuota: 50, diaryCount: 143, sessionCount: 508,
      lastLoginAt: stamp(0, '07:15'), createdAt: stamp(210, '23:47'), riskFlag: 1
    },
    {
      id: 10003, nickname: '陈皮乌龙', avatar: '陈', openidMasked: 'o9dQ****7hT3', phone: '188****1120',
      gender: 0, status: 1, aiDailyQuota: 30, diaryCount: 41, sessionCount: 158,
      lastLoginAt: stamp(1, '22:03'), createdAt: stamp(64, '12:25'), riskFlag: 0
    },
    {
      id: 10004, nickname: '海边的卡夫卡', avatar: '海', openidMasked: 'oW2n****4sM9', phone: '—',
      gender: 1, status: 0, aiDailyQuota: 20, diaryCount: 12, sessionCount: 46,
      lastLoginAt: stamp(9, '19:31'), createdAt: stamp(48, '09:16'), riskFlag: 3
    },
    {
      id: 10005, nickname: '一号种子用户', avatar: '一', openidMasked: 'oP5r****8cK1', phone: '177****6633',
      gender: 0, status: 1, aiDailyQuota: 100, diaryCount: 198, sessionCount: 742,
      lastLoginAt: stamp(0, '09:02'), createdAt: stamp(365, '10:00'), riskFlag: 2
    },
    {
      id: 10006, nickname: '月亮邮差', avatar: '月', openidMasked: 'oL8t****3wF6', phone: '150****9902',
      gender: 2, status: 1, aiDailyQuota: 50, diaryCount: 67, sessionCount: 226,
      lastLoginAt: stamp(2, '21:44'), createdAt: stamp(132, '20:05'), riskFlag: 0
    },
    {
      id: 10007, nickname: '薄荷汽水', avatar: '薄', openidMasked: 'oB4y****6jR0', phone: '136****4457',
      gender: 2, status: 1, aiDailyQuota: 50, diaryCount: 29, sessionCount: 101,
      lastLoginAt: stamp(3, '18:26'), createdAt: stamp(38, '15:40'), riskFlag: 0
    },
    {
      id: 10008, nickname: '旧书摊老板', avatar: '旧', openidMasked: 'oR6u****1aN5', phone: '—',
      gender: 1, status: 1, aiDailyQuota: 50, diaryCount: 5, sessionCount: 17,
      lastLoginAt: stamp(11, '16:08'), createdAt: stamp(12, '11:22'), riskFlag: 0
    }
  ],
  tasks: [
    {
      id: 9001, source: 'ai_output', bizType: 'chat_message', bizId: 2001, riskLevel: 3,
      riskLabel: '20001 广告导流', description: 'AI 回复中出现外部联系方式', status: 0,
      reporterUserId: null, createdAt: stamp(0, '08:58'), handler: null, handledAt: null
    },
    {
      id: 9002, source: 'user_report', bizType: 'chat_message', bizId: 2002, riskLevel: 3,
      riskLabel: '举报原因：骚扰', description: '对方连续发送添加好友请求，疑似引流',
      status: 0, reporterUserId: 10006, createdAt: stamp(0, '07:21'), handler: null, handledAt: null
    },
    {
      id: 9003, source: 'media_check', bizType: 'avatar', bizId: 3001, riskLevel: 2,
      riskLabel: '微信返回：疑似违规图片', description: '头像审核未通过，等待人工复核',
      status: 0, reporterUserId: null, createdAt: stamp(0, '09:05'), handler: null, handledAt: null
    },
    {
      id: 9004, source: 'user_report', bizType: 'diary', bizId: 1003, riskLevel: 2,
      riskLabel: '举报原因：泄露他人隐私', description: '日记内容包含可识别的他人真实姓名与住址',
      status: 1, reporterUserId: 10003, createdAt: stamp(1, '22:37'), handler: 'lin.y', handledAt: stamp(0, '08:10')
    },
    {
      id: 9005, source: 'ai_output', bizType: 'diary', bizId: 1001, riskLevel: 1,
      riskLabel: '低置信度命中', description: '生成日记含轻微情绪化表达，自动标记抽检',
      status: 0, reporterUserId: null, createdAt: stamp(1, '23:02'), handler: null, handledAt: null
    },
    {
      id: 9006, source: 'manual', bizType: 'diary', bizId: 1004, riskLevel: 1,
      riskLabel: '人工抽检', description: '本周随机抽检样本，无投诉',
      status: 2, reporterUserId: null, createdAt: stamp(2, '16:40'), handler: 'zhou.q', handledAt: stamp(1, '10:15')
    },
    {
      id: 9007, source: 'user_report', bizType: 'nickname', bizId: 3002, riskLevel: 3,
      riskLabel: '举报原因：营销昵称', description: '昵称使用“代理加盟”字样进行营销',
      status: 0, reporterUserId: 10001, createdAt: stamp(2, '11:12'), handler: null, handledAt: null
    },
    {
      id: 9008, source: 'ai_output', bizType: 'chat_message', bizId: 2003, riskLevel: 2,
      riskLabel: '21000 不当内容', description: 'AI 回复包含医疗建议措辞',
      status: 3, reporterUserId: null, createdAt: stamp(3, '14:18'), handler: 'lin.y', handledAt: stamp(2, '09:30')
    },
    {
      id: 9009, source: 'media_check', bizType: 'avatar', bizId: 3003, riskLevel: 1,
      riskLabel: '微信返回：低风险', description: '头像模糊，疑似非真人照片',
      status: 0, reporterUserId: null, createdAt: stamp(3, '19:55'), handler: null, handledAt: null
    },
    {
      id: 9010, source: 'manual', bizType: 'memory', bizId: 4001, riskLevel: 1,
      riskLabel: '长期记忆抽检', description: '记忆条目包含不完整地址信息',
      status: 0, reporterUserId: null, createdAt: stamp(4, '10:26'), handler: null, handledAt: null
    }
  ],
  logs: [
    { id: 7001, adminUsername: 'lin.y', action: 'audit_block', targetType: 'content_audit_task', targetId: '9002', reason: '确认营销引流，屏蔽消息', ip: '10.12.3.41', result: 0, createdAt: stamp(0, '09:10') },
    { id: 7002, adminUsername: 'zhou.q', action: 'login', targetType: 'admin_user', targetId: '2', reason: '—', ip: '10.12.5.87', result: 0, createdAt: stamp(0, '08:52') },
    { id: 7003, adminUsername: 'lin.y', action: 'ban_user', targetType: 'user', targetId: '10004', reason: '多次发布违规头像，暂停账号 7 天', ip: '10.12.3.41', result: 0, createdAt: stamp(1, '17:33') },
    { id: 7004, adminUsername: 'admin', action: 'config_change', targetType: 'ai_config', targetId: 'runtime', reason: 'AI 每日配额由 40 上调至 50', ip: '10.12.0.9', result: 0, createdAt: stamp(1, '11:05') },
    { id: 7005, adminUsername: 'zhou.q', action: 'audit_pass', targetType: 'content_audit_task', targetId: '9004', reason: '用户已自行脱敏，予以通过', ip: '10.12.5.87', result: 0, createdAt: stamp(1, '10:15') },
    { id: 7006, adminUsername: 'admin', action: 'data_export', targetType: 'export_task', targetId: 'exp-20261030-01', reason: '月度合规审计导出', ip: '10.12.0.9', result: 0, createdAt: stamp(5, '15:41') },
    { id: 7007, adminUsername: 'lin.y', action: 'audit_block', targetType: 'content_audit_task', targetId: '9008', reason: '医疗建议内容不适宜展示', ip: '10.12.3.41', result: 0, createdAt: stamp(2, '09:30') },
    { id: 7008, adminUsername: 'zhou.q', action: 'logout', targetType: 'admin_user', targetId: '2', reason: '—', ip: '10.12.5.87', result: 0, createdAt: stamp(2, '18:02') },
    { id: 7009, adminUsername: 'admin', action: 'create', targetType: 'admin_user', targetId: '4', reason: '新增只读账号 viewer_02', ip: '10.12.0.9', result: 0, createdAt: stamp(3, '10:44') },
    { id: 7010, adminUsername: 'lin.y', action: 'delete', targetType: 'diary', targetId: '3091', reason: '用户申诉，确认内容重复生成', ip: '10.12.3.41', result: 0, createdAt: stamp(3, '16:20') },
    { id: 7011, adminUsername: 'zhou.q', action: 'quota_adjust', targetType: 'user', targetId: '10005', reason: '种子用户配额调整为 100', ip: '10.12.5.87', result: 0, createdAt: stamp(4, '09:12') },
    { id: 7012, adminUsername: 'unknown', action: 'login', targetType: 'admin_user', targetId: '—', reason: '密码错误（第 3 次）', ip: '203.0.113.77', result: 1, errCode: 'AUTH_401', createdAt: stamp(4, '23:07') }
  ],
  config: {
    minSupportVersion: '1.4.0',
    aiDailyLimit: 50,
    announcement: '本周六 02:00–04:00 进行数据库主从切换，期间日记生成可能延迟约 10 分钟。',
    features: { aiImage: false, voiceInput: true, memoryRecall: true, subscribePush: true },
    reviewAutoBlock: true
  }
}

const contents = {
  'chat_message:2001': {
    title: '对话消息 · 2026-11-04 08:56',
    owner: '山茶与雾 · 10001',
    body:
      '你最近是不是压力很大？我这边有个副业社群，加 V：diary_growth01，每天稳定三位数，\n名额只剩最后 3 个，晚了就没了。',
    meta: [
      ['消息 ID', '2001'], ['会话 ID', '88213'], ['审核来源', 'AI 输出复审'], ['首次命中', '20001 广告导流']
    ]
  },
  'chat_message:2002': {
    title: '对话消息 · 2026-11-04 07:18',
    owner: '月亮邮差 · 10006',
    body:
      '（被举报消息）在吗？可以认识一下吗？\n我的微信号是 moon_mail_88，加我一下吧，这个小程序聊天不方便。',
    meta: [
      ['消息 ID', '2002'], ['会话 ID', '88190'], ['举报人', '月亮邮差 · 10006'], ['举报原因', '骚扰 / 引流']
    ]
  },
  'chat_message:2003': {
    title: '对话消息 · 2026-11-01 14:15',
    owner: '陈皮乌龙 · 10003',
    body:
      '你这个症状大概率是偏头痛，不用去医院，直接吃两片布洛芬，再配合我推荐的这个保健品，三天就能好。',
    meta: [
      ['消息 ID', '2003'], ['会话 ID', '87644'], ['审核来源', 'AI 输出复审'], ['风险标签', '21000 不当内容']
    ]
  },
  'diary:1001': {
    title: '今天把桌子擦了三遍',
    owner: '山茶与雾 · 10001',
    body:
      '今天的工作像一堵缓慢移动的墙。我把桌面擦了三遍，把笔按颜色排好，还是没等到那个可以开始的时刻。\n\n晚上回家路上下了小雨，便利店门口的灯很亮。我买了一杯热的豆浆，突然觉得今天也没有那么糟。',
    meta: [
      ['日记 ID', '1001'], ['归属日期', '2026-11-03'], ['心情', '低落 → 平静'], ['字数', '186 字'], ['生成类型', 'AI 自动生成']
    ]
  },
  'diary:1003': {
    title: '住在对门的王阿姨',
    owner: '陈皮乌龙 · 10003',
    body:
      '今天在日记里写了对门王阿姨的事。她住在 3 号楼 2 单元 402，一个人带着孩子，最近总是半夜吵架。\n\n我知道这样写不太好，但那一刻我真的很想记录下来。',
    meta: [
      ['日记 ID', '1003'], ['归属日期', '2026-11-02'], ['举报人', '陈皮乌龙 · 10003'], ['举报原因', '泄露他人隐私']
    ]
  },
  'diary:1004': {
    title: '大概是一个普通的周三',
    owner: '海边的卡夫卡 · 10004',
    body:
      '下午三点，阳光刚好落在键盘上。我把上周没写完的方案补完了，奖励自己一杯冰美式。\n\n最近开始早睡，虽然还不太习惯。',
    meta: [
      ['日记 ID', '1004'], ['归属日期', '2026-11-02'], ['抽检结论', '无风险'], ['字数', '94 字']
    ]
  },
  'avatar:3001': {
    title: '头像 · 用户 10007',
    owner: '薄荷汽水 · 10007',
    body: '（图片内容）头像为一张模糊的二维码截图，边缘被裁切。\n微信图片安全接口返回 suggest=review，label=21000。',
    meta: [
      ['头像 ID', '3001'], ['用户', '薄荷汽水 · 10007'], ['审核来源', '图片异步审核'], ['微信建议', 'review']
    ]
  },
  'avatar:3003': {
    title: '头像 · 用户 10008',
    owner: '旧书摊老板 · 10008',
    body: '（图片内容）一张书架与旧书的照片，光线较暗，无明显文字。',
    meta: [
      ['头像 ID', '3003'], ['用户', '旧书摊老板 · 10008'], ['审核来源', '图片异步审核'], ['微信建议', 'pass']
    ]
  },
  'nickname:3002': {
    title: '昵称 · 用户 10004',
    owner: '海边的卡夫卡 · 10004',
    body: '当前昵称：代理加盟联系我\n\n该昵称包含营销词汇，举报人来自用户 10001。',
    meta: [
      ['用户', '海边的卡夫卡 · 10004'], ['昵称', '代理加盟联系我'], ['举报人', '山茶与雾 · 10001'], ['举报原因', '营销昵称']
    ]
  },
  'memory:4001': {
    title: '长期记忆 · 用户 10006',
    owner: '月亮邮差 · 10006',
    body: '记忆片段：“住在春熙路附近，具体小区是 XX 公寓 7 栋，平时晚上十点后才有空。”\n\n该条目由 AI 记忆提取生成，含较精确地址描述。',
    meta: [
      ['记忆 ID', '4001'], ['用户', '月亮邮差 · 10006'], ['来源', '每日记忆提取'], ['召回次数', '4']
    ]
  }
}

function chartSeries(days) {
  const base = [2016, 1934, 2087, 2211, 2298, 2376, 2240, 2094, 2318, 2405, 2286, 2352, 2477, 2391]
  const diary = [842, 806, 911, 968, 1024, 1093, 981, 902, 1038, 1107, 1041, 1082, 1164, 1077]
  const out = []
  for (let i = 0; i < days; i++) {
    const d = new Date(today)
    d.setDate(d.getDate() - (days - 1 - i))
    const idx = 14 - days + i
    out.push({
      label: `${pad(d.getMonth() + 1)}/${pad(d.getDate())}`,
      date: `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`,
      dau: base[idx] + ((idx * 7) % 23) - 11,
      diaries: diary[idx] + ((idx * 11) % 17) - 8,
      aiCalls: Math.round((diary[idx] + 400) * 2.35),
      cost: Number(((diary[idx] + 400) * 0.0092).toFixed(2))
    })
  }
  return out
}

const statsCache = { 7: chartSeries(7), 30: chartSeries(14) }

let nextLogId = 7100
let mockClock = 9 * 60 + 21

function nowStamp() {
  const minutes = mockClock++
  return stamp(0, `${pad(Math.floor(minutes / 60))}:${pad(minutes % 60)}`)
}

function fail(code, message) {
  const error = new Error(message)
  error.code = code
  throw error
}

const delay = (ms = 420) => new Promise((r) => setTimeout(r, ms))

function pushLog(action, targetType, targetId, reason, result = 0, errCode) {
  const session = JSON.parse(localStorage.getItem('daylive_admin_session') || 'null')
  db.logs.unshift({
    id: nextLogId++,
    adminUsername: session?.username || 'admin',
    action,
    targetType,
    targetId: String(targetId),
    reason: reason || '—',
    ip: '10.12.0.9',
    result,
    errCode,
    createdAt: nowStamp()
  })
}

export const mock = {
  async login({ username, password }) {
    await delay()
    const accounts = {
      admin: { password: 'admin123', role: 'admin' },
      auditor: { password: 'audit123', role: 'auditor' },
      viewer: { password: 'view123', role: 'viewer' }
    }
    const account = accounts[username.trim().toLowerCase()]
    if (!account || account.password !== password) {
      fail('AUTH_401', '账号或密码不正确（演示环境请使用页脚提供的账号）')
    }
    pushLog('login', 'admin_user', '1', '后台登录')
    return { access_token: `mock.${role2token(account.role)}.${Date.now()}`, role: account.role, username }
  },

  async logout() {
    await delay(200)
    pushLog('logout', 'admin_user', '1', '后台登出')
    return { ok: true }
  },

  async stats({ dateRange = '7d' } = {}) {
    await delay(360)
    const days = dateRange === '30d' ? 14 : 7
    const series = statsCache[days]
    const last = series[series.length - 1]
    const prev = series[series.length - 2]
    return {
      series,
      dau: last.dau,
      dauDelta: ((last.dau - prev.dau) / prev.dau) * 100,
      diaryCount: last.diaries,
      diaryDelta: ((last.diaries - prev.diaries) / prev.diaries) * 100,
      aiCalls: last.aiCalls,
      aiCost: last.cost,
      aiCallStats: {
        monthCalls: 128940,
        monthTokens: 41_200_000,
        monthCost: 1284.3,
        avgLatency: 1.9,
        successRate: 99.2,
        byModel: [
          { model: '通义千问 qwen-max', calls: 68240, share: 0.53, cost: 742.1 },
          { model: '豆包 doubao-pro', calls: 41210, share: 0.32, cost: 386.4 },
          { model: '文心 ernie-4', calls: 19490, share: 0.15, cost: 155.8 }
        ]
      },
      kafkaLag: {
        topics: [
          { topic: 'ai.memory.extract.trigger', lag: 26, status: 'ok' },
          { topic: 'ai.diary.generate.trigger', lag: 118, status: 'warn' },
          { topic: 'ai.result.callback', lag: 4, status: 'ok' },
          { topic: 'ai.memory.embedding.trigger', lag: 342, status: 'warn' }
        ],
        deadLetter: 2
      },
      review: {
        pending: db.tasks.filter((t) => t.status === 0 || t.status === 1).length,
        high: db.tasks.filter((t) => t.status === 0 && t.riskLevel === 3).length,
        handledToday: db.tasks.filter((t) => t.status === 2 && t.handledAt?.startsWith('2026-11-04')).length
          + db.tasks.filter((t) => t.status === 3).length,
        ignored: db.tasks.filter((t) => t.status === 3).length
      },
      system: [
        { name: 'Spring Boot 业务集群', detail: '2 节点 / 正常', status: 'ok' },
        { name: 'Python AI 服务', detail: 'P99 2.4s / 正常', status: 'ok' },
        { name: 'Kafka', detail: 'DLT 2 条待重试', status: 'warn' },
        { name: 'MySQL 主从', detail: '延迟 0.3s / 正常', status: 'ok' },
        { name: 'Redis', detail: '命中率 98.7%', status: 'ok' },
        { name: 'DashVector', detail: '对账差集 7 条', status: 'warn' }
      ]
    }
  },

  async tasks({ status = '', source = '', riskLevel = '', pageNum = 1, pageSize = 20 } = {}) {
    await delay()
    let list = db.tasks.slice()
    if (status !== '' && status !== null && status !== undefined) {
      list = list.filter((t) => String(t.status) === String(status))
    }
    if (source) list = list.filter((t) => t.source === source)
    if (riskLevel) list = list.filter((t) => String(t.riskLevel) === String(riskLevel))
    const total = list.length
    const start = (Number(pageNum) - 1) * Number(pageSize)
    const paged = list.slice(start, start + Number(pageSize)).map((t) => ({
      ...t,
      sourceText: sourceLabel[t.source],
      bizText: bizLabel[t.bizType],
      contentPreview: contents[`${t.bizType}:${t.bizId}`]?.body.split('\n')[0] ?? '内容已删除'
    }))
    return { list: paged, total }
  },

  async reports(params = {}) {
    return this.tasks({ ...params, source: 'user_report' })
  },

  async content({ type, id }) {
    await delay(260)
    const item = contents[`${type}:${id}`]
    if (!item) fail('40001', '内容不存在或已被删除')
    pushLog('update', type, id, '审核只读查看内容')
    return item
  },

  async handleTask(id, { action, reason }) {
    await delay(420)
    const task = db.tasks.find((t) => t.id === Number(id))
    if (!task) fail('40001', '工单不存在')
    if (task.status === 2 || task.status === 3) fail('40044', '工单已处理，请刷新列表')
    const map = { pass: 'audit_pass', block: 'audit_block', hide: 'audit_block', delete_content: 'delete', ban_user: 'ban_user', warn_user: 'update' }
    task.status = action === 'warn_user' ? 3 : 2
    task.handler = 'admin'
    task.handledAt = nowStamp()
    pushLog(map[action] || 'update', 'content_audit_task', id, reason || '工单处理')
    if (action === 'ban_user') {
      const user = db.users.find((u) => u.riskFlag >= 2)
      if (user) user.status = 0
    }
    return { ok: true }
  },

  async users({ keyword = '', status = '', pageNum = 1, pageSize = 8 } = {}) {
    await delay()
    let list = db.users.slice()
    if (keyword) {
      const k = keyword.trim().toLowerCase()
      list = list.filter((u) =>
        [u.nickname, u.openidMasked, u.phone, String(u.id)].some((v) => String(v).toLowerCase().includes(k))
      )
    }
    if (status !== '' && status !== null) list = list.filter((u) => String(u.status) === String(status))
    const total = list.length
    const start = (Number(pageNum) - 1) * Number(pageSize)
    return { list: list.slice(start, start + Number(pageSize)), total }
  },

  async setUserStatus(id, { status, reason }) {
    await delay(400)
    const user = db.users.find((u) => u.id === Number(id))
    if (!user) fail('40001', '用户不存在')
    user.status = Number(status)
    pushLog(user.status === 0 ? 'ban_user' : 'unban_user', 'user', id, reason || '账号状态变更')
    return { ok: true }
  },

  async getConfig() {
    await delay(300)
    return JSON.parse(JSON.stringify(db.config))
  },

  async saveConfig(payload) {
    await delay(460)
    const diff = []
    if (payload.aiDailyLimit !== db.config.aiDailyLimit) {
      diff.push(`AI 每日配额 ${db.config.aiDailyLimit} → ${payload.aiDailyLimit}`)
    }
    if (payload.minSupportVersion !== db.config.minSupportVersion) {
      diff.push(`最低版本 ${db.config.minSupportVersion} → ${payload.minSupportVersion}`)
    }
    Object.keys(payload.features || {}).forEach((k) => {
      if (payload.features[k] !== db.config.features[k]) diff.push(`功能开关 ${k} → ${payload.features[k] ? '开' : '关'}`)
    })
    db.config = { ...db.config, ...payload, features: { ...db.config.features, ...payload.features } }
    pushLog('config_change', 'ai_config', 'runtime', diff.join('；') || '配置保存')
    return { ok: true }
  },

  async logs({ operator = '', action = '', targetType = '', targetId = '', ip = '', pageNum = 1, pageSize = 10 } = {}) {
    await delay()
    let list = db.logs.slice()
    if (operator) list = list.filter((l) => l.adminUsername.includes(operator.trim()))
    if (action) list = list.filter((l) => l.action === action)
    if (targetType) list = list.filter((l) => l.targetType === targetType)
    if (targetId) list = list.filter((l) => l.targetId.includes(targetId.trim()))
    if (ip) list = list.filter((l) => l.ip.includes(ip.trim()))
    const total = list.length
    const start = (Number(pageNum) - 1) * Number(pageSize)
    return {
      list: list.slice(start, start + Number(pageSize)).map((l) => ({
        ...l,
        actionText: actionLabel[l.action] || l.action,
        targetText: bizLabel[l.targetType] || l.targetType
      })),
      total
    }
  },

  async exportLogs(filters) {
    await delay(520)
    const all = await this.logs({ ...filters, pageNum: 1, pageSize: 999 })
    pushLog('data_export', 'export_task', 'exp-' + Date.now(), '审计日志导出')
    return all.list
  }
}

function role2token(role) {
  return { admin: 'adm', auditor: 'adt', viewer: 'viw' }[role] || role
}

export { contents }
