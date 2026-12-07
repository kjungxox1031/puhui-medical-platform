<template>
  <div class="campus-map">
    <svg class="campus-svg" viewBox="0 0 1000 600" preserveAspectRatio="xMidYMid meet">
      <rect x="0" y="0" width="1000" height="600" fill="#f3f8f2"/>

      <!-- 绿化区域 -->
      <g>
        <rect v-for="(green, index) in greens" :key="'green-' + index"
              :x="green.x" :y="green.y" :width="green.w" :height="green.h"
              rx="16" fill="#e1efda"/>
      </g>

      <!-- 道路 -->
      <g>
        <rect x="0" y="505" width="1000" height="42" fill="#ffffff"/>
        <line x1="0" y1="526" x2="1000" y2="526" stroke="#e6c96f" stroke-width="1" stroke-dasharray="12 10"/>
        <rect x="100" y="228" width="800" height="14" fill="#ffffff"/>
        <rect x="218" y="90" width="14" height="415" fill="#ffffff"/>
        <rect x="640" y="90" width="14" height="415" fill="#ffffff"/>
        <text x="500" y="582" text-anchor="middle" class="road-name">一 环 路 西 二 段</text>
      </g>

      <!-- 楼栋 -->
      <g v-for="building in placedBuildings" :key="building.name"
         :class="['bld', selected === building.name ? 'active' : '']"
         @click="$emit('select', building.name)">
        <rect :x="building.x" :y="building.y" :width="building.w" :height="building.h"
              rx="6" :fill="building.color" class="bld-body"/>
        <text :x="building.x + building.w / 2" :y="building.y + building.h / 2 - (building.sub ? 6 : 0)"
              text-anchor="middle" class="bld-name">{{ building.main }}</text>
        <text v-if="building.sub" :x="building.x + building.w / 2" :y="building.y + building.h / 2 + 10"
              text-anchor="middle" class="bld-sub">{{ building.sub }}</text>
        <text :x="building.x + building.w / 2" :y="building.y + building.h - 6"
              text-anchor="middle" class="bld-count">{{ building.count }} 个科室</text>
        <circle v-if="selected === building.name"
                :cx="building.x + building.w / 2" :cy="building.y - 14" r="7"
                fill="#0f8b7f" class="bld-pin"/>
        <line v-if="selected === building.name"
              :x1="building.x + building.w / 2" :y1="building.y - 7"
              :x2="building.x + building.w / 2" :y2="building.y"
              stroke="#0f8b7f" stroke-width="2"/>
      </g>

      <!-- 入口与标识 -->
      <g>
        <path d="M460 500 L466 486 L454 486 Z" fill="#e2574c"/>
        <text x="470" y="500" class="gate-name">医院正门</text>
        <text x="300" y="456" class="entry-name">门诊入口</text>
        <line x1="300" y1="444" x2="300" y2="452" stroke="#8aa79f" stroke-width="1"/>
        <text x="120" y="500" class="entry-name">急诊入口</text>
        <text x="560" y="500" class="entry-name">停车场入口</text>
        <circle cx="905" cy="440" r="12" fill="#d9ecf6" stroke="#9cc4d6"/>
        <text x="905" y="445" text-anchor="middle" class="entry-name">水</text>
      </g>

      <!-- 指北针 -->
      <g>
        <circle cx="920" cy="70" r="30" fill="#ffffff" stroke="#dbe6e2"/>
        <path d="M920 48 L928 74 L920 68 L912 74 Z" fill="#0f8b7f"/>
        <text x="920" y="38" text-anchor="middle" class="compass-name">北</text>
        <text x="920" y="112" text-anchor="middle" class="compass-name">南</text>
        <text x="958" y="75" text-anchor="middle" class="compass-name">东</text>
        <text x="882" y="75" text-anchor="middle" class="compass-name">西</text>
      </g>
    </svg>
    <div class="campus-tip">点击楼栋可查看该楼栋楼层科室分布</div>
  </div>
</template>

<script>
  const PRESETS = [
    {keys: ['门诊'], x: 280, y: 330, w: 330, h: 110, color: '#f6d9a0'},
    {keys: ['第一住院', '外科'], x: 670, y: 270, w: 180, h: 110, color: '#f3e2a5'},
    {keys: ['第二住院', '内科'], x: 280, y: 262, w: 170, h: 60, color: '#f3e2a5'},
    {keys: ['医技'], x: 470, y: 262, w: 130, h: 60, color: '#bcd9f0'},
    {keys: ['急诊'], x: 120, y: 430, w: 85, h: 55, color: '#f6c1b3'},
    {keys: ['行政'], x: 690, y: 400, w: 85, h: 65, color: '#c7e3d2'},
    {keys: ['食堂'], x: 790, y: 405, w: 75, h: 55, color: '#d7e6cf'},
    {keys: ['营养'], x: 300, y: 150, w: 140, h: 55, color: '#bcd9f0'},
    {keys: ['高压氧'], x: 455, y: 150, w: 115, h: 55, color: '#bcd9f0'},
    {keys: ['教学', '科研', '培训'], x: 660, y: 150, w: 130, h: 60, color: '#c9def0'},
    {keys: ['药剂', '药房'], x: 870, y: 200, w: 70, h: 90, color: '#bcd9f0'},
    {keys: ['停车'], x: 560, y: 460, w: 60, h: 40, color: '#dfe3e1'}
  ]

  export default {
    props: {
      buildings: {
        type: Array,
        default() {
          return []
        }
      },
      selected: {
        type: String,
        default: ''
      }
    },

    data() {
      return {
        greens: [
          {x: 60, y: 60, w: 120, h: 80},
          {x: 600, y: 60, w: 100, h: 60},
          {x: 840, y: 70, w: 110, h: 70},
          {x: 70, y: 280, w: 110, h: 130},
          {x: 880, y: 355, w: 75, h: 110},
          {x: 360, y: 460, w: 160, h: 32}
        ]
      }
    },

    computed: {
      placedBuildings() {
        const used = []
        const result = []

        const place = (building, preset) => {
          used.push(preset)
          const name = building.name || ''
          const match = name.match(/^(.+?)\s*[（(](.+?)[）)]/)
          result.push({
            name: name,
            main: match ? match[1] : name,
            sub: match ? match[2] : '',
            count: building.deptCount || 0,
            x: preset.x,
            y: preset.y,
            w: preset.w,
            h: preset.h,
            color: preset.color
          })
        }

        ;(this.buildings || []).forEach(building => {
          const preset = PRESETS.find(item => {
            if (used.indexOf(item) !== -1) {
              return false
            }
            return item.keys.some(key => (building.name || '').indexOf(key) !== -1)
          })
          if (preset) {
            place(building, preset)
          }
        })

        ;(this.buildings || []).forEach(building => {
          const alreadyPlaced = result.some(item => item.name === building.name)
          if (alreadyPlaced) {
            return
          }
          const preset = PRESETS.find(item => used.indexOf(item) === -1)
          if (preset) {
            place(building, preset)
          }
        })

        return result
      }
    }
  }
</script>

<style scoped>
  .campus-map {
    background: #fff;
    border: 1px solid #e6eeed;
    padding: 10px;
  }

  .campus-svg {
    width: 100%;
    display: block;
  }

  .bld {
    cursor: pointer;
  }

  .bld-body {
    stroke: #9fb9cf;
    stroke-width: 1.2;
    transition: all .2s;
  }

  .bld:hover .bld-body {
    stroke: #0f8b7f;
    stroke-width: 2;
  }

  .bld.active .bld-body {
    stroke: #0f8b7f;
    stroke-width: 2.5;
  }

  .bld-name {
    font-size: 13px;
    fill: #24413f;
    letter-spacing: 1px;
  }

  .bld.active .bld-name {
    fill: #0a6f66;
    font-weight: bold;
  }

  .bld-sub {
    font-size: 11px;
    fill: #5d7d79;
  }

  .bld-count {
    font-size: 10px;
    fill: #7d9490;
  }

  .bld-pin {
    animation: pulse 1.4s infinite;
  }

  @keyframes pulse {
    0% {
      opacity: .9;
      transform: scale(1);
    }
    70% {
      opacity: .25;
      transform: scale(1.6);
    }
    100% {
      opacity: .9;
      transform: scale(1);
    }
  }

  .road-name {
    font-size: 13px;
    fill: #8a9b99;
    letter-spacing: 6px;
  }

  .gate-name {
    font-size: 11px;
    fill: #c94f43;
  }

  .entry-name {
    font-size: 11px;
    fill: #7f918f;
  }

  .compass-name {
    font-size: 11px;
    fill: #5d7d79;
  }

  .campus-tip {
    padding: 8px 4px 2px;
    font-size: 12px;
    color: #9aaba8;
  }
</style>