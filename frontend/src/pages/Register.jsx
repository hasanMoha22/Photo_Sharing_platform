import React from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router-dom'
import toast from 'react-hot-toast'
import { useAuth } from '../context/AuthContext'
import { extractErrorMessage } from '../api/client'
import Input from '../components/Input'
import Button from '../components/Button'

export default function Register() {
  const { register: registerUser } = useAuth()
  const navigate = useNavigate()
  const { register, handleSubmit, setValue, formState: { errors, isSubmitting } } = useForm()

  const onSubmit = async (data) => {
    try {
      const user = await registerUser(data.name, data.email, data.password, data.role)
      toast.success(`Welcome, ${user.name}`)
      navigate(user.role === 'ADMIN' ? '/admin/dashboard' : '/team/dashboard', { replace: true })
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Registration failed'))
    }
  }

  const onFormSubmit = (event) => {
    const formData = new FormData(event.currentTarget)
    for (const field of ['name', 'email', 'password', 'role']) {
      setValue(field, formData.get(field) || '')
    }
    void handleSubmit(onSubmit)(event)
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-gradient-to-br from-brand-50 via-white to-slate-50 px-4">
      <div className="w-full max-w-sm rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
        <h1 className="mb-6 text-center text-xl font-bold text-slate-800">Create an account</h1>

        <form onSubmit={onFormSubmit} autoComplete="on" className="space-y-4">
          <Input label="Full name" autoComplete="name" error={errors.name?.message} {...register('name', { required: 'Name is required' })} />
          <Input
            label="Email"
            type="email"
            autoComplete="email"
            error={errors.email?.message}
            {...register('email', { required: 'Email is required' })}
          />
          <Input
            label="Password"
            type="password"
            autoComplete="new-password"
            error={errors.password?.message}
            {...register('password', { required: 'Password is required', minLength: { value: 6, message: 'At least 6 characters' } })}
          />
          <label className="block">
            <span className="mb-1 block text-sm font-medium text-slate-700">Role</span>
            <select
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm shadow-sm focus:border-brand-500 focus:ring-2 focus:ring-brand-100"
              {...register('role', { required: true })}
              defaultValue="TEAM_MEMBER"
            >
              <option value="ADMIN">Admin</option>
              <option value="TEAM_MEMBER">Team Member</option>
            </select>
          </label>
          <Button type="submit" className="w-full" loading={isSubmitting}>
            Create account
          </Button>
        </form>

        <p className="mt-6 text-center text-sm text-slate-500">
          Already have an account?{' '}
          <Link to="/login" className="font-medium text-brand-600 hover:underline">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  )
}
