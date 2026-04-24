<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  createAdminGenre,
  createAdminTag,
  deleteAdminGenre,
  deleteAdminTag,
  fetchAdminGenres,
  fetchAdminTags,
  refreshAdminGenreCache,
  updateAdminGenre,
  updateAdminTag,
} from '@/api/admin'
import type { GenreVO, TagVO } from '@/types/api'

type GenreDraft = {
  name: string
  parentId: string
  sortNo: string
}

type TagDraft = {
  name: string
  tagType: string
}

const genres = ref<GenreVO[]>([])
const tags = ref<TagVO[]>([])
const loading = ref(false)
const submitting = ref(false)
const actionKey = ref('')
const tagTypeFilter = ref('')
const errorMessage = ref('')
const actionMessage = ref('')

const createGenreForm = reactive({
  name: '',
  parentId: '',
  sortNo: '0',
})

const createTagForm = reactive({
  name: '',
  tagType: 'MOOD',
})

const genreEdits = reactive<Record<string, GenreDraft>>({})
const tagEdits = reactive<Record<string, TagDraft>>({})

function ensureGenreEdit(genre: GenreVO) {
  const key = String(genre.genreId)
  if (!genreEdits[key]) {
    genreEdits[key] = {
      name: genre.name,
      parentId: genre.parentId ? String(genre.parentId) : '',
      sortNo: String(genre.sortNo ?? 0),
    }
  }
}

function ensureTagEdit(tag: TagVO) {
  const key = String(tag.tagId)
  if (!tagEdits[key]) {
    tagEdits[key] = {
      name: tag.name,
      tagType: tag.tagType,
    }
  }
}

function genreDraft(genre: GenreVO): GenreDraft {
  ensureGenreEdit(genre)
  return genreEdits[String(genre.genreId)]!
}

function tagDraft(tag: TagVO): TagDraft {
  ensureTagEdit(tag)
  return tagEdits[String(tag.tagId)]!
}

async function loadData() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [genreData, tagData] = await Promise.all([
      fetchAdminGenres(),
      fetchAdminTags(tagTypeFilter.value.trim() || undefined),
    ])
    genres.value = genreData
    tags.value = tagData
    for (const genre of genreData) {
      ensureGenreEdit(genre)
    }
    for (const tag of tagData) {
      ensureTagEdit(tag)
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '标签与类型数据加载失败'
  } finally {
    loading.value = false
  }
}

function normalizeOptionalNumber(value: string): number | null {
  if (!value.trim()) {
    return null
  }
  const parsed = Number(value.trim())
  return Number.isInteger(parsed) && parsed > 0 ? parsed : null
}

async function submitCreateGenre() {
  submitting.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await createAdminGenre({
      name: createGenreForm.name.trim(),
      parentId: normalizeOptionalNumber(createGenreForm.parentId),
      sortNo: createGenreForm.sortNo.trim() ? Number(createGenreForm.sortNo.trim()) : 0,
    })
    actionMessage.value = '类型创建成功'
    createGenreForm.name = ''
    createGenreForm.parentId = ''
    createGenreForm.sortNo = '0'
    await loadData()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '类型创建失败'
  } finally {
    submitting.value = false
  }
}

async function submitUpdateGenre(genreId: number) {
  const key = String(genreId)
  const draft = genreEdits[key]
  if (!draft) {
    return
  }
  actionKey.value = `genre-${genreId}`
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await updateAdminGenre(genreId, {
      name: draft.name.trim(),
      parentId: normalizeOptionalNumber(draft.parentId),
      sortNo: draft.sortNo.trim() ? Number(draft.sortNo.trim()) : 0,
    })
    actionMessage.value = `类型 #${genreId} 更新成功`
    await loadData()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '类型更新失败'
  } finally {
    actionKey.value = ''
  }
}

async function submitDeleteGenre(genreId: number) {
  actionKey.value = `genre-delete-${genreId}`
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await deleteAdminGenre(genreId)
    actionMessage.value = `类型 #${genreId} 已删除`
    await loadData()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '类型删除失败'
  } finally {
    actionKey.value = ''
  }
}

async function submitRefreshGenreCache() {
  actionKey.value = 'genre-refresh'
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await refreshAdminGenreCache()
    actionMessage.value = '类型缓存刷新成功'
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '类型缓存刷新失败'
  } finally {
    actionKey.value = ''
  }
}

async function submitCreateTag() {
  submitting.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await createAdminTag({
      name: createTagForm.name.trim(),
      tagType: createTagForm.tagType.trim().toUpperCase(),
    })
    actionMessage.value = '标签创建成功'
    createTagForm.name = ''
    await loadData()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '标签创建失败'
  } finally {
    submitting.value = false
  }
}

async function submitUpdateTag(tagId: number) {
  const key = String(tagId)
  const draft = tagEdits[key]
  if (!draft) {
    return
  }
  actionKey.value = `tag-${tagId}`
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await updateAdminTag(tagId, {
      name: draft.name.trim(),
      tagType: draft.tagType.trim().toUpperCase(),
    })
    actionMessage.value = `标签 #${tagId} 更新成功`
    await loadData()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '标签更新失败'
  } finally {
    actionKey.value = ''
  }
}

async function submitDeleteTag(tagId: number) {
  actionKey.value = `tag-delete-${tagId}`
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await deleteAdminTag(tagId)
    actionMessage.value = `标签 #${tagId} 已删除`
    await loadData()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '标签删除失败'
  } finally {
    actionKey.value = ''
  }
}

onMounted(() => {
  void loadData()
})
</script>

<template>
  <section
    class="deck-workspace"
    data-e2e="admin-tags-page"
  >
    <aside class="deck-sidebar p-5">
      <p class="deck-kicker">Dictionary Config</p>
      <h2 class="mt-3 deck-heading">标签与类型管理</h2>
      <p class="mt-4 deck-copy">
        维护影片标签和类型字典，支持新增、编辑、删除，并可手动刷新类型缓存。
      </p>
      <RouterLink
        class="deck-button deck-button-muted mt-5 w-full"
        to="/admin"
      >
        返回管理首页
      </RouterLink>

      <div class="mt-6 space-y-3">
        <input
          v-model="tagTypeFilter"
          class="deck-input"
          placeholder="标签类型过滤，如 MOOD"
          type="search"
          @keyup.enter="loadData"
        >
        <button
          class="deck-button deck-button-primary w-full"
          :disabled="loading"
          type="button"
          @click="loadData"
        >
          {{ loading ? '加载中...' : '刷新列表' }}
        </button>
        <button
          class="deck-button deck-button-warning w-full"
          :disabled="actionKey === 'genre-refresh'"
          type="button"
          @click="submitRefreshGenreCache"
        >
          刷新类型缓存
        </button>
      </div>

      <div class="rail-stat mt-6">
        <p class="deck-kicker text-[0.6rem]">Genres / Tags</p>
        <p class="rail-number mt-2 text-neutral-950">{{ genres.length }} / {{ tags.length }}</p>
        <p class="mt-1 text-sm text-[var(--app-muted)]">当前加载条目</p>
      </div>
    </aside>

    <div class="space-y-4">
      <section class="deck-panel-strong p-5 sm:p-6">
        <p class="deck-kicker">Taxonomy Ops</p>
        <h3 class="mt-2 text-3xl font-black text-neutral-950">标签与类型配置台</h3>
        <p class="mt-3 deck-copy">
          标签删除前需先解除电影关联；类型删除前需确保没有电影仍在引用该类型。
        </p>
      </section>

      <p
        v-if="errorMessage"
        class="deck-alert deck-alert-error"
      >
        {{ errorMessage }}
      </p>
      <p
        v-if="actionMessage"
        class="deck-alert deck-alert-success"
      >
        {{ actionMessage }}
      </p>

      <div class="grid gap-5 xl:grid-cols-2">
        <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
          <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Genres</p>
          <h3 class="mt-2 text-2xl font-semibold text-slate-950">类型管理</h3>

          <div class="mt-4 grid gap-3">
            <input
              v-model="createGenreForm.name"
              class="deck-input"
              placeholder="新类型名称"
              type="text"
            >
            <div class="grid gap-3 sm:grid-cols-2">
              <input
                v-model="createGenreForm.parentId"
                class="deck-input"
                min="1"
                placeholder="父类型 ID（可选）"
                type="number"
              >
              <input
                v-model="createGenreForm.sortNo"
                class="deck-input"
                min="0"
                placeholder="排序号"
                type="number"
              >
            </div>
            <button
              class="deck-button deck-button-primary"
              :disabled="submitting"
              type="button"
              @click="submitCreateGenre"
            >
              {{ submitting ? '提交中...' : '新增类型' }}
            </button>
          </div>

          <div class="mt-5 space-y-3">
            <article
              v-for="genre in genres"
              :key="genre.genreId"
              class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-4"
            >
              <p class="text-xs text-[var(--app-muted)]">#{{ genre.genreId }}</p>
              <div class="mt-2 grid gap-2">
                <input
                  v-model="genreDraft(genre).name"
                  class="deck-input"
                  type="text"
                >
                <div class="grid gap-2 sm:grid-cols-2">
                  <input
                    v-model="genreDraft(genre).parentId"
                    class="deck-input"
                    min="1"
                    placeholder="父类型 ID"
                    type="number"
                  >
                  <input
                    v-model="genreDraft(genre).sortNo"
                    class="deck-input"
                    min="0"
                    placeholder="排序号"
                    type="number"
                  >
                </div>
              </div>
              <div class="mt-3 grid grid-cols-2 gap-2">
                <button
                  class="deck-button deck-button-success px-3 py-2 text-sm"
                  :disabled="actionKey === `genre-${genre.genreId}`"
                  type="button"
                  @click="submitUpdateGenre(genre.genreId)"
                >
                  保存
                </button>
                <button
                  class="deck-button deck-button-danger px-3 py-2 text-sm"
                  :disabled="actionKey === `genre-delete-${genre.genreId}`"
                  type="button"
                  @click="submitDeleteGenre(genre.genreId)"
                >
                  删除
                </button>
              </div>
            </article>
          </div>
        </section>

        <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
          <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Tags</p>
          <h3 class="mt-2 text-2xl font-semibold text-slate-950">标签管理</h3>

          <div class="mt-4 grid gap-3">
            <input
              v-model="createTagForm.name"
              class="deck-input"
              placeholder="新标签名称"
              type="text"
            >
            <input
              v-model="createTagForm.tagType"
              class="deck-input"
              placeholder="标签类型，例如 MOOD"
              type="text"
            >
            <button
              class="deck-button deck-button-primary"
              :disabled="submitting"
              type="button"
              @click="submitCreateTag"
            >
              {{ submitting ? '提交中...' : '新增标签' }}
            </button>
          </div>

          <div class="mt-5 space-y-3">
            <article
              v-for="tag in tags"
              :key="tag.tagId"
              class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-4"
            >
              <p class="text-xs text-[var(--app-muted)]">#{{ tag.tagId }}</p>
              <div class="mt-2 grid gap-2 sm:grid-cols-2">
                <input
                  v-model="tagDraft(tag).name"
                  class="deck-input"
                  type="text"
                >
                <input
                  v-model="tagDraft(tag).tagType"
                  class="deck-input"
                  type="text"
                >
              </div>
              <div class="mt-3 grid grid-cols-2 gap-2">
                <button
                  class="deck-button deck-button-success px-3 py-2 text-sm"
                  :disabled="actionKey === `tag-${tag.tagId}`"
                  type="button"
                  @click="submitUpdateTag(tag.tagId)"
                >
                  保存
                </button>
                <button
                  class="deck-button deck-button-danger px-3 py-2 text-sm"
                  :disabled="actionKey === `tag-delete-${tag.tagId}`"
                  type="button"
                  @click="submitDeleteTag(tag.tagId)"
                >
                  删除
                </button>
              </div>
            </article>
          </div>
        </section>
      </div>
    </div>
  </section>
</template>
