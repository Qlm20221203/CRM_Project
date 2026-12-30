import { createRouter, createWebHistory } from 'vue-router'
import Login from './views/Login.vue'
import Layout from './views/Layout.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: Login },
    {
      path: '/',
      component: Layout,
      children: [
        { path: '', redirect: '/dashboard' },
        { path: 'dashboard', component: () => import('./views/Dashboard.vue') },
        { path: 'customers', component: () => import('./views/Customers.vue') },
        { path: 'orders', component: () => import('./views/Orders.vue') },
        { path: 'docs', component: () => import('./views/Docs.vue') },
        { path: 'leads', component: () => import('./views/Leads.vue') },
        { path: 'profile', component: () => import('./views/Profile.vue') },
        { path: 'sequence', component: () => import('./views/Sequence.vue') },
        { path: 'analytics', component: () => import('./views/Analytics.vue') },
        { path: 'settings', component: () => import('./views/Settings.vue') }
      ]
    }
  ]
})

router.beforeEach((to) => {
  if (to.path !== '/login' && !localStorage.getItem('token')) {
    return '/login'
  }
})

export default router
