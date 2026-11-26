import { describe, expect, it } from 'vitest'
import { filterMenuByRole, menuItems } from '@/common/routes'

describe('filterMenuByRole', () => {
  it('返回空菜单当角色为空', () => {
    expect(filterMenuByRole(menuItems, null)).toEqual([])
  })

  it('游客仅可见游客菜单', () => {
    const items = filterMenuByRole(menuItems, 'VISITOR')

    expect(items.map((item) => item.id)).toContain('chat')
    expect(items.map((item) => item.id)).not.toContain('admin')
  })

  it('管理员可见后台菜单及子菜单', () => {
    const items = filterMenuByRole(menuItems, 'ADMIN')
    const admin = items.find((item) => item.id === 'admin')

    expect(admin).toBeDefined()
    expect(admin?.children?.map((item) => item.id)).toContain('admin-stats')
  })
})
