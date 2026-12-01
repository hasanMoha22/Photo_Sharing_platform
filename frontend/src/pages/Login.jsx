import React from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate, useLocation } from 'react-router-dom'
import toast from 'react-hot-toast'
import { useAuth } from '../context/AuthContext'
import { extractErrorMessage } from '../api/client'
import Input from '../components/Input'
import Button from '../components/Button'

export default function Login() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const { register, handleSubmit, setValue, formState: { errors, isSubmitting } } = useForm()

  const onSubmit = async (data) => {
    try {
      const user = await login(data.email, data.password)
      const redirectTo = location.state?.from?.pathname || (user.role === 'ADMIN' ? '/admin/dashboard' : '/team/dashboard')
      navigate(redirectTo, { replace: true })
      toast.success(`Welcome back, ${user.name}`)
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Invalid email or password'))
    }
  }

  const onFormSubmit = (event) => {
    const formData = new FormData(event.currentTarget)
    setValue('email', formData.get('email') || '')
    setValue('password', formData.get('password') || '')
    void handleSubmit(onSubmit)(event)
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-gradient-to-br from-brand-50 via-white to-slate-50 px-4">
      <div className="w-full max-w-sm rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="mb-6 text-center">
          <div className="mx-auto mb-3 flex h-10 w-10 items-center justify-center rounded-xl bg-brand-600 text-sm font-bold text-white">
            PS
          </div>
          <h1 className="text-xl font-bold text-slate-800">Sign in</h1>
          <p className="mt-1 text-sm text-slate-500">Photo Sharing Platform</p>
        </div>

        <form onSubmit={onFormSubmit} autoComplete="on" className="space-y-4">
          <Input
            label="Email"
            type="email"
            autoComplete="username"
            placeholder="admin@trizenai-demo.com"
            error={errors.email?.message}
            {...register('email', { required: 'Email is required' })}
          />
          <Input
            label="Password"
            type="password"
            autoComplete="current-password"
            placeholder="••••••••"
            error={errors.password?.message}
            {...register('password', { required: 'Password is required' })}
          />
          <Button type="submit" className="w-full" loading={isSubmitting}>
            Sign in
          </Button>
        </form>

        <p className="mt-6 text-center text-sm text-slate-500">
          No account?{' '}
          <Link to="/register" className="font-medium text-brand-600 hover:underline">
            Register
          </Link>
        </p>

        <div className="mt-6 rounded-lg bg-slate-50 p-3 text-xs text-slate-500">
          <p className="font-medium text-slate-600">Demo credentials</p>
          <p>Admin: admin@trizenai-demo.com / Admin@12345</p>
          <p>Team Member: photographer@trizenai-demo.com / Team@12345</p>
        </div>
      </div>
    </div>
  )
}
