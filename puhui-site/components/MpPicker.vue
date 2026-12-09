<template>
  <div class="mp-picker" @click="onRootClick">
    <slot/>
    <select
      v-if="mode === 'selector'"
      class="mp-picker-native"
      :value="String(value)"
      @change="onSelect"
    >
      <option v-for="(item, index) in range" :key="index" :value="String(index)">{{ item }}</option>
    </select>
    <input
      v-else
      class="mp-picker-native"
      readonly
      :value="regionText"
    />
    <div v-if="mode !== 'selector' && regionVisible" class="mp-region-mask" @click.stop="closeRegion">
      <div class="mp-region-sheet" @click.stop>
        <div class="mp-region-head">
          <span class="mp-region-cancel" @click="closeRegion">取消</span>
          <span class="mp-region-title">选择所在地区</span>
          <span class="mp-region-confirm" @click="confirmRegion">确定</span>
        </div>
        <div class="mp-region-body">
          <div class="mp-region-row">
            <span class="mp-region-label">省份</span>
            <select class="mp-region-select" :value="draft.province" @change="onProvinceChange">
              <option value="">请选择省份</option>
              <option v-for="item in provinces" :key="item" :value="item">{{ item }}</option>
            </select>
          </div>
          <div class="mp-region-row">
            <span class="mp-region-label">城市</span>
            <select class="mp-region-select" :value="draft.city" :disabled="!draft.province" @change="onCityChange">
              <option value="">请选择城市</option>
              <option v-for="item in cities" :key="item" :value="item">{{ item }}</option>
            </select>
          </div>
          <div class="mp-region-row">
            <span class="mp-region-label">区县</span>
            <select class="mp-region-select" :value="draft.area" :disabled="!draft.city" @change="onAreaChange">
              <option value="">请选择区县</option>
              <option v-for="item in areas" :key="item" :value="item">{{ item }}</option>
            </select>
          </div>
          <div class="mp-region-row">
            <span class="mp-region-label">街道</span>
            <select class="mp-region-select" :value="draft.street" :disabled="!draft.area" @change="onStreetChange">
              <option value="">请选择街道</option>
              <option v-for="item in streets" :key="item" :value="item">{{ item }}</option>
            </select>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import pcas from 'china-division/dist/pcas.json'

export default {
  props: {
    mode: { type: String, default: 'selector' },
    range: { type: Array, default: () => [] },
    value: { type: [Number, String, Array], default: 0 },
    field: { type: String, default: '' },
    list: { type: String, default: '' }
  },
  data () {
    return {
      regionVisible: false,
      provinces: [],
      cities: [],
      areas: [],
      streets: [],
      draft: { province: '', city: '', area: '', street: '' }
    }
  },
  computed: {
    regionText () {
      return Array.isArray(this.value) ? this.value.filter(Boolean).join('') : String(this.value || '')
    }
  },
  methods: {
    emitChange (value) {
      this.$emit('change', {
        type: 'change',
        detail: { value },
        target: { dataset: { field: this.field, list: this.list } },
        currentTarget: { dataset: { field: this.field, list: this.list } }
      })
    },
    onSelect (e) {
      this.emitChange(Number(e.target.value))
    },
    onRootClick () {
      if (this.mode === 'selector') return
      this.openRegion()
    },
    async loadRegions () {
      if (this._pcas) return this._pcas
      this._pcas = pcas
      return this._pcas
    },
    resolveRegion (data, text) {
      if (!text) return null
      const province = Object.keys(data).find((item) => text.indexOf(item) === 0)
      if (!province) return null
      const cities = Object.keys(data[province] || {})
      const city = cities.find((item) => text.indexOf(province + item) === 0)
      if (!city) return [province]
      const areas = Object.keys(data[province][city] || {})
      const area = areas.find((item) => text.indexOf(province + city + item) === 0)
      if (!area) return [province, city]
      const streets = (data[province][city][area] || [])
      const street = streets.find((item) => text.indexOf(item) >= 0)
      return street ? [province, city, area, street] : [province, city, area]
    },
    async openRegion () {
      if (this.regionVisible) return
      const data = await this.loadRegions()
      this.provinces = Object.keys(data)
      let parts = Array.isArray(this.value) ? this.value.filter(Boolean) : []
      if (parts.length < 2) {
        const resolved = this.resolveRegion(data, this.regionText)
        if (resolved) parts = resolved
      }
      const province = parts[0] && this.provinces.indexOf(parts[0]) >= 0 ? parts[0] : ''
      const cities = province ? Object.keys(data[province] || {}) : []
      const city = parts[1] && cities.indexOf(parts[1]) >= 0 ? parts[1] : ''
      const areas = province && city ? Object.keys((data[province] || {})[city] || {}) : []
      const area = parts[2] && areas.indexOf(parts[2]) >= 0 ? parts[2] : ''
      const streets = province && city && area ? (data[province][city][area] || []).slice() : []
      const street = parts[3] && streets.indexOf(parts[3]) >= 0 ? parts[3] : ''
      this.cities = cities
      this.areas = areas
      this.streets = streets
      this.draft = { province, city, area, street }
      this.regionVisible = true
    },
    closeRegion () {
      this.regionVisible = false
    },
    onProvinceChange (e) {
      const province = e.target.value
      const cities = province ? Object.keys(this._pcas[province] || {}) : []
      this.cities = cities
      this.areas = []
      this.streets = []
      this.draft = { province, city: '', area: '', street: '' }
    },
    onCityChange (e) {
      const city = e.target.value
      const areas = city ? Object.keys(this._pcas[this.draft.province][city] || {}) : []
      this.areas = areas
      this.streets = []
      this.draft = Object.assign({}, this.draft, { city, area: '', street: '' })
    },
    onAreaChange (e) {
      const area = e.target.value
      const streets = area
        ? (this._pcas[this.draft.province][this.draft.city][area] || []).slice()
        : []
      this.streets = streets
      this.draft = Object.assign({}, this.draft, { area, street: '' })
    },
    onStreetChange (e) {
      this.draft = Object.assign({}, this.draft, { street: e.target.value })
    },
    confirmRegion () {
      const d = this.draft
      if (!d.province || !d.city || !d.area) {
        return
      }
      const value = [d.province, d.city, d.area]
      if (d.street) value.push(d.street)
      this.emitChange(value)
      this.regionVisible = false
    }
  }
}
</script>

<style scoped>
.mp-picker {
  position: relative;
}

.mp-picker-native {
  position: absolute;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
  margin: 0;
  padding: 0;
  border: none;
  outline: none;
  background: transparent;
  opacity: 0;
  cursor: pointer;
  font-size: 16px;
  -webkit-appearance: none;
  appearance: none;
}

.mp-region-mask {
  position: fixed;
  left: 0;
  top: 0;
  right: 0;
  bottom: 0;
  z-index: 1000;
  background: rgba(0, 0, 0, 0.45);
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.mp-region-sheet {
  width: 100%;
  max-width: 480px;
  background: #ffffff;
  border-radius: 16px 16px 0 0;
  padding-bottom: env(safe-area-inset-bottom);
}

.mp-region-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 48px;
  padding: 0 16px;
  border-bottom: 1px solid #f0f0f0;
}

.mp-region-title {
  font-size: 16px;
  font-weight: 600;
  color: #1a1a1a;
}

.mp-region-cancel {
  font-size: 15px;
  color: #8a8f99;
  padding: 6px 4px;
}

.mp-region-confirm {
  font-size: 15px;
  color: #0f766e;
  font-weight: 600;
  padding: 6px 4px;
}

.mp-region-body {
  padding: 12px 16px 20px;
}

.mp-region-row {
  display: flex;
  align-items: center;
  min-height: 52px;
  border-bottom: 1px solid #f4f4f4;
}

.mp-region-row:last-child {
  border-bottom: none;
}

.mp-region-label {
  width: 64px;
  flex-shrink: 0;
  font-size: 15px;
  color: #333333;
}

.mp-region-select {
  flex: 1;
  min-width: 0;
  height: 44px;
  font-size: 15px;
  color: #1a1a1a;
  background: #ffffff;
  border: none;
  outline: none;
  -webkit-appearance: none;
  appearance: none;
}

.mp-region-select:disabled {
  color: #b8bcc4;
}
</style>