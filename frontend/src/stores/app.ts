import { defineStore } from 'pinia'

export const useAppStore = defineStore('app', {
  state: () => ({
    sidebarCollapsed: false,
    /** 会话列表版本号：对话页改动会话后自增，桌面端侧栏据此重新拉取。 */
    conversationsTick: 0,
    /** 「新建对话」指令计数：桌面端侧栏触发，对话页监听到后清空当前会话。 */
    newChatTick: 0,
  }),
  actions: {
    toggleSidebar() {
      this.sidebarCollapsed = !this.sidebarCollapsed
    },
    bumpConversations() {
      this.conversationsTick += 1
    },
    requestNewChat() {
      this.newChatTick += 1
    },
  },
})
