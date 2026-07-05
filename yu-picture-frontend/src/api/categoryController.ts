// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** addCategory POST /api/category/add */
export async function addCategoryUsingPost(body: API.CategoryAddRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/category/add', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** editCategory POST /api/category/edit */
export async function editCategoryUsingPost(body: API.CategoryEditRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/category/edit', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** deleteCategory POST /api/category/delete */
export async function deleteCategoryUsingPost(body: API.DeleteRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/category/delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listCategoryByPage POST /api/category/list/page */
export async function listCategoryByPageUsingPost(body: API.CategoryQueryRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponsePageCategoryVO_>('/api/category/list/page', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listAllCategories GET /api/category/list/all */
export async function listAllCategoriesUsingGet(options?: { [key: string]: any }) {
  return request<API.BaseResponseListCategoryVO_>('/api/category/list/all', {
    method: 'GET',
    ...(options || {}),
  })
}
