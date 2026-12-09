module.exports = {
  ssr: false,
  components: true,
  server: {
    host: '0.0.0.0',
    port: 3000
  },
  /*
  ** Headers of the page
  */
  head: {
    title: '普惠医疗挂号平台',
    meta: [
      { charset: 'utf-8' },
      { name: 'viewport', content: 'width=device-width, initial-scale=1' },
      { hid: 'description', name: 'description', content: '普惠医疗挂号平台' }
    ],
    link: [
      { rel: 'icon', type: 'image/png', href: '/logo.png' }
    ]
  },
  /*
  ** Customize the progress bar color
  */
  loading: { color: '#3B8070' },
  /*
  ** Build configuration
  */
  build: {
    /*
    ** Run ESLint on save
    */
    extend (config, { isDev, isClient }) {
      if (isDev && isClient) {
        config.module.rules.push({
          enforce: 'pre',
          test: /\.(js|vue)$/,
          loader: 'eslint-loader',
          exclude: /(node_modules)/
        })
      }
      config.module.rules.push({
        enforce: 'pre',
        test: /assets[\\/]css[\\/][^\\/]+\.css$/,
        use: [{ loader: require('path').resolve(__dirname, 'tools/legacy-css-scope.js') }]
      })
    }
  },
  plugins: [
    { src: '~/plugins/myPlugin.js', ssr: false }
  ]
}