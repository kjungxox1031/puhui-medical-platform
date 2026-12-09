<template>
  <div class="hosp-nav" v-show="false"></div>
</template>

<script>
  export default {
    props: {
      hospital: {
        type: Object,
        default() {
          return {}
        }
      },
      hoscode: {
        type: String,
        default: ''
      },
      active: {
        type: String,
        default: 'booking'
      }
    }
  }
</script>

<style scoped>
  .hosp-nav {
    display: none;
  }
</style>