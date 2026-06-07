<template>
  <div class="albums-page">
    <van-nav-bar title="我的相册" fixed placeholder>
      <template #right>
        <van-icon name="plus" size="20" @click="showCreateDialog = true" />
      </template>
    </van-nav-bar>

    <van-pull-refresh v-model="refreshing" @refresh="loadAlbums">
      <div class="albums-list">
        <!-- 已分享相册 -->
        <div class="album-card shared-album-card" @click="goToSharedAlbum">
          <div class="album-header">
            <div class="album-name">已分享</div>
            <van-icon name="arrow" />
          </div>
          <div class="album-desc">查看已通过审核的分享图片</div>
          <div class="album-footer">
            <span class="pic-count">已分享的图片</span>
            <van-tag size="mini" type="success">已审核</van-tag>
          </div>
        </div>
        
        <!-- 普通相册列表 -->
        <div v-if="albums.length === 0" class="empty">
          <van-empty description="还没有相册，快去创建一个吧" />
        </div>
        <div v-else>
          <div
            v-for="album in albums"
            :key="album.albumId"
            class="album-card"
          >
          <div class="album-header">
            <div class="album-name" @click="goToAlbumDetail(album.albumId)">{{ album.name }}</div>
            <div class="album-actions">
              <van-icon name="edit" size="18" class="edit-icon" @click.stop="openEditDialog(album)" />
              <van-icon name="arrow" @click.stop="goToAlbumDetail(album.albumId)" />
            </div>
          </div>
          <div class="album-desc" v-if="album.desc" @click="goToAlbumDetail(album.albumId)">{{ album.desc }}</div>
          <div class="album-footer" @click="goToAlbumDetail(album.albumId)">
            <span class="pic-count">{{ album.picCount }} 张</span>
            <van-tag size="mini" :type="album.privacy === 0 ? 'primary' : 'default'">
              {{ album.privacy === 0 ? '公开' : '私密' }}
            </van-tag>
          </div>
        </div>
        </div>
      </div>
    </van-pull-refresh>

    <!-- 创建相册对话框 -->
    <van-dialog
      v-model:show="showCreateDialog"
      title="创建相册"
      show-cancel-button
      @confirm="createAlbumHandler"
    >
      <van-form>
        <van-cell-group inset>
          <van-field
            v-model="newAlbum.name"
            label="相册名称"
            placeholder="请输入相册名称（2-50位）"
            :rules="[{ required: true, message: '请输入相册名称' }]"
          />
          <van-field
            v-model="newAlbum.desc"
            label="相册描述"
            placeholder="请输入相册描述（可选）"
            type="textarea"
            rows="3"
          />
          <van-field
            :model-value="getPrivacyText(newAlbum.privacy)"
            label="隐私设置"
            placeholder="请选择"
            readonly
            is-link
            @click="showPrivacyPicker = true"
          />
        </van-cell-group>
      </van-form>
    </van-dialog>

    <!-- 编辑相册对话框 -->
    <van-dialog
      v-model:show="showEditDialog"
      title="编辑相册"
      show-cancel-button
      @confirm="updateAlbumHandler"
    >
      <van-form>
        <van-cell-group inset>
          <van-field
            v-model="editAlbum.name"
            label="相册名称"
            placeholder="请输入相册名称（2-50位）"
            :rules="[{ required: true, message: '请输入相册名称' }]"
          />
          <van-field
            v-model="editAlbum.desc"
            label="相册描述"
            placeholder="请输入相册描述（可选）"
            type="textarea"
            rows="3"
          />
          <van-field
            :model-value="getPrivacyText(editAlbum.privacy)"
            label="隐私设置"
            placeholder="请选择"
            readonly
            is-link
            @click="showEditPrivacyPicker = true"
          />
        </van-cell-group>
      </van-form>
    </van-dialog>

    <van-popup v-model:show="showPrivacyPicker" position="bottom">
      <van-picker
        :columns="privacyOptions"
        @confirm="onConfirmPrivacy"
        @cancel="showPrivacyPicker = false"
      />
    </van-popup>

    <van-popup v-model:show="showEditPrivacyPicker" position="bottom">
      <van-picker
        :columns="privacyOptions"
        @confirm="onConfirmEditPrivacy"
        @cancel="showEditPrivacyPicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getAlbumList, createAlbum as createAlbumApi, updateAlbum as updateAlbumApi } from '@/api/album'
import type { Album } from '@/types/album'
import { showSuccessToast, showFailToast, showDialog } from 'vant'

const router = useRouter()

const albums = ref<Album[]>([])
const refreshing = ref(false)
const showCreateDialog = ref(false)
const showEditDialog = ref(false)
const showPrivacyPicker = ref(false)
const showEditPrivacyPicker = ref(false)

const newAlbum = reactive({
  name: '',
  desc: '',
  privacy: 1 // 默认设置为仅自己可见
})

const editAlbum = reactive({
  albumId: 0,
  name: '',
  desc: '',
  privacy: 0
})

const privacyOptions = [
  { text: '公开', value: 0 },
  { text: '仅自己可见', value: 1 }
]

const getPrivacyText = (privacy: number) => {
  return privacyOptions.find(opt => opt.value === privacy)?.text || '公开'
}

const loadAlbums = async () => {
  refreshing.value = true
  try {
    const res = await getAlbumList()
    albums.value = res
  } catch (error) {
    showFailToast('加载相册列表失败')
  } finally {
    refreshing.value = false
  }
}

const createAlbumHandler = async () => {
  if (!newAlbum.name.trim()) {
    showFailToast('请输入相册名称')
    return
  }

  try {
    await createAlbumApi({
      name: newAlbum.name,
      desc: newAlbum.desc || undefined,
      privacy: newAlbum.privacy
    })
    showSuccessToast('创建成功')
    showCreateDialog.value = false
    newAlbum.name = ''
    newAlbum.desc = ''
    newAlbum.privacy = 1 // 重置为仅自己可见
    loadAlbums()
  } catch (error) {
    showFailToast('创建失败')
  }
}

const onConfirmPrivacy = ({ selectedOptions }: any) => {
  newAlbum.privacy = selectedOptions[0].value
  showPrivacyPicker.value = false
}

const onConfirmEditPrivacy = ({ selectedOptions }: any) => {
  editAlbum.privacy = selectedOptions[0].value
  showEditPrivacyPicker.value = false
}

const openEditDialog = (album: Album) => {
  editAlbum.albumId = album.albumId
  editAlbum.name = album.name
  editAlbum.desc = album.desc || ''
  editAlbum.privacy = album.privacy
  showEditDialog.value = true
}

const updateAlbumHandler = async () => {
  if (!editAlbum.name.trim()) {
    showFailToast('请输入相册名称')
    return
  }

  try {
    await updateAlbumApi({
      albumId: editAlbum.albumId,
      name: editAlbum.name,
      desc: editAlbum.desc || undefined,
      privacy: editAlbum.privacy
    })
    showSuccessToast('更新成功')
    showEditDialog.value = false
    loadAlbums()
  } catch (error) {
    showFailToast('更新失败')
  }
}

const goToAlbumDetail = (albumId: number) => {
  router.push(`/album/${albumId}`)
}

const goToSharedAlbum = () => {
  router.push('/album/shared')
}

onMounted(() => {
  loadAlbums()
})
</script>

<style scoped>
.albums-page {
  min-height: 100vh;
  background-color: #f5f5f5;
}

.empty {
  padding: 4rem 0;
}

.albums-list {
  padding: 0.5rem;
}

.album-card {
  background-color: #fff;
  border-radius: 0.5rem;
  padding: 1rem;
  margin-bottom: 0.5rem;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.album-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.5rem;
}

.album-actions {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.edit-icon {
  color: #1989fa;
  cursor: pointer;
}

.album-name {
  font-size: 1rem;
  font-weight: 500;
  color: #333;
}

.album-desc {
  font-size: 0.875rem;
  color: #666;
  margin-bottom: 0.5rem;
}

.album-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.pic-count {
  font-size: 0.75rem;
  color: #999;
}

.shared-album-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.shared-album-card:active {
  transform: scale(0.98);
}

.shared-album-card .album-name,
.shared-album-card .album-desc {
  color: #fff;
}

.shared-album-card .pic-count {
  color: rgba(255, 255, 255, 0.9);
}

.shared-album-card .van-icon {
  color: #fff;
}
</style>

