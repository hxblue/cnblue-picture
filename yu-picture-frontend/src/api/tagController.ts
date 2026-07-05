// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** addTag POST /api/tag/add */
export async function addTagUsingPost(body: API.TagAddRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/tag/add', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** editTag POST /api/tag/edit */
export async function editTagUsingPost(body: API.TagEditRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/tag/edit', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** deleteTag POST /api/tag/delete */
export async function deleteTagUsingPost(body: API.DeleteRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/tag/delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listTagByPage POST /api/tag/list/page */
export async function listTagByPageUsingPost(body: API.TagQueryRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponsePageTagVO_>('/api/tag/list/page', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listAllTags GET /api/tag/list/all */
export async function listAllTagsUsingGet(options?: { [key: string]: any }) {
  return request<API.BaseResponseListTagVO_>('/api/tag/list/all', {
    method: 'GET',
    ...(options || {}),
  })
}
