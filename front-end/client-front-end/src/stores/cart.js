/**
 * 购物车状态管理
 */
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { cartApi } from '@/api'
import { showToast } from 'vant'

export const useCartStore = defineStore('cart', () => {
  // ========== 状态 ==========
  const items = ref([])
  const loading = ref(false)

  // ========== 计算 ==========
  const count = computed(() => {
    return items.value.reduce((sum, item) => sum + (item.quantity || 0), 0)
  })

  const selectedItems = computed(() => {
    return items.value.filter(item => item.selected)
  })

  const selectedCount = computed(() => {
    return selectedItems.value.reduce((sum, item) => sum + (item.quantity || 0), 0)
  })

  const totalAmount = computed(() => {
    return selectedItems.value.reduce((sum, item) => {
      const price = item.skuStock?.price || item.product?.price || 0
      return sum + price * (item.quantity || 0)
    }, 0)
  })

  // ========== 方法 ==========
  /**
   * 获取购物车列表
   */
  async function fetchCart() {
    loading.value = true
    try {
      const data = await cartApi.listMine()
      items.value = (data || []).map(item => ({
        ...item,
        selected: false
      }))
    } catch (error) {
      console.error('获取购物车失败', error)
    } finally {
      loading.value = false
    }
  }

  /**
   * 添加商品到购物车
   * @param {Object} params
   * @param {number} params.productId - 商品ID
   * @param {number} params.skuId - SKU ID
   * @param {string} params.specs - 规格
   * @param {number} params.quantity - 数量
   * @returns {Promise<boolean>} 是否成功
   */
  async function add(params) {
    try {
      await cartApi.add(params)
      await fetchCart()
      return true
    } catch (error) {
      console.error('添加购物车失败', error)
      throw error
    }
  }

  /**
   * 更新商品数量
   * @param {number} cartId - 购物车ID
   * @param {number} quantity - 数量
   */
  async function updateQuantity(cartId, quantity) {
    try {
      await cartApi.updateQuantity(cartId, quantity)
      await fetchCart()
    } catch (error) {
      console.error('更新数量失败', error)
    }
  }

  /**
   * 更新商品规格
   * @param {Object} data
   */
  async function updateSpecs(data) {
    try {
      await cartApi.updateSpecs(data)
      await fetchCart()
    } catch (error) {
      console.error('更新规格失败', error)
    }
  }

  /**
   * 删除购物车商品
   * @param {number} id - 购物车ID
   */
  async function removeById(id) {
    try {
      await cartApi.removeByIds([id])
      showToast({ type: 'success', message: '已删除' })
      await fetchCart()
    } catch (error) {
      console.error('删除失败', error)
    }
  }

  /**
   * 批量删除购物车商品
   * @param {number[]} ids - 购物车ID数组
   */
  async function removeByIds(ids) {
    try {
      await cartApi.removeByIds(ids)
      showToast({ type: 'success', message: `已删除${ids.length}个商品` })
      await fetchCart()
    } catch (error) {
      console.error('批量删除失败', error)
      throw error
    }
  }

  /**
   * 清空购物车
   */
  async function clear() {
    try {
      await cartApi.clear()
      items.value = []
      showToast({ type: 'success', message: '购物车已清空' })
    } catch (error) {
      console.error('清空失败', error)
    }
  }

  /**
   * 切换选中状态
   * @param {number} id - 购物车ID
   */
  function toggleSelect(id) {
    const item = items.value.find(item => item.id === id)
    if (item) {
      item.selected = !item.selected
    }
  }

  /**
   * 全选/取消全选
   * @param {boolean} selected - 是否选中
   */
  function selectAll(selected) {
    items.value.forEach(item => {
      item.selected = selected
    })
  }

  /**
   * 获取选中的购物车ID列表
   */
  function getSelectedIds() {
    return selectedItems.value.map(item => item.id)
  }

  return {
    items,
    loading,
    count,
    selectedItems,
    selectedCount,
    totalAmount,
    fetchCart,
    add,
    updateQuantity,
    updateSpecs,
    removeById,
    removeByIds,
    clear,
    toggleSelect,
    selectAll,
    getSelectedIds
  }
})
