import { useEffect, useState } from 'react'
import { createEmployee, getEmployee, updateEmployee } from '../services/EmployeeService'
import { listDepartments } from '../services/DepartmentService'
import { useNavigate, useParams } from 'react-router-dom'

const EMPTY_FORM = {
  firstName: '',
  lastName: '',
  email: '',
  phone: '',
  designation: '',
  salary: '',
  status: 'ACTIVE',
  joiningDate: '',
  departmentId: '',
}

const STATUS_OPTIONS = ['ACTIVE', 'INACTIVE', 'ON_LEAVE', 'TERMINATED']

const EmployeeComponent = () => {
  const [form, setForm] = useState(EMPTY_FORM)
  const [departments, setDepartments] = useState([])
  const [errors, setErrors] = useState({})
  const [apiError, setApiError] = useState('')
  const [departmentError, setDepartmentError] = useState('')
  const [departmentsLoaded, setDepartmentsLoaded] = useState(false)
  const [loadError, setLoadError] = useState('')
  const [loadedId, setLoadedId] = useState()

  const { id } = useParams()
  const navigator = useNavigate()

  useEffect(() => {
    listDepartments()
      .then((response) => {
        setDepartments(response.data)
        setDepartmentsLoaded(true)
      })
      .catch((error) => setDepartmentError(error.response?.data?.message || 'Could not load departments.'))
  }, [])

  useEffect(() => {
    let active = true
    setLoadError('')
    if (id) {
      getEmployee(id)
        .then((response) => {
          if (!active) return
          const e = response.data
          setForm({
            firstName: e.firstName || '',
            lastName: e.lastName || '',
            email: e.email || '',
            phone: e.phone || '',
            designation: e.designation || '',
            salary: e.salary ?? '',
            status: e.status || 'ACTIVE',
            joiningDate: e.joiningDate || '',
            departmentId: e.departmentId ?? '',
          })
          setLoadedId(id)
        })
        .catch((error) => {
          if (active) setLoadError(error.response?.data?.message || 'Could not load the employee.')
        })
    }
    return () => { active = false }
  }, [id])

  const canSubmit = departmentsLoaded && (!id || loadedId === id)

  const handleChange = (e) =>
    setForm({ ...form, [e.target.name]: e.target.value })

  function buildPayload() {
    return {
      firstName: form.firstName,
      lastName: form.lastName,
      email: form.email,
      phone: form.phone || null,
      designation: form.designation || null,
      salary: form.salary === '' ? null : Number(form.salary),
      status: form.status,
      joiningDate: form.joiningDate || null,
      departmentId: form.departmentId === '' ? null : Number(form.departmentId),
      ...(id && form.departmentId === '' ? { clearDepartment: true } : {}),
    }
  }

  function saveOrUpdateEmployee(e) {
    e.preventDefault()
    if (!canSubmit) return
    setApiError('')

    if (!validateForm()) return

    const payload = buildPayload()
    const action = id ? updateEmployee(id, payload) : createEmployee(payload)

    action
      .then(() => navigator('/employees'))
      .catch((error) => {
        const data = error.response?.data
        if (data?.validationErrors) {
          setErrors(data.validationErrors)
        } else {
          setApiError(data?.message || 'Something went wrong. Please try again.')
        }
      })
  }

  function validateForm() {
    const next = {}
    if (!form.firstName.trim()) next.firstName = 'First name is required'
    if (!form.lastName.trim()) next.lastName = 'Last name is required'
    if (!form.email.trim()) next.email = 'Email is required'
    setErrors(next)
    return Object.keys(next).length === 0
  }

  return (
    <div className="container">
      <br />
      <div className="row">
        <div className="card col-md-8 offset-md-2">
          <h2 className="text-center mt-3">{id ? 'Update Employee' : 'Add Employee'}</h2>
          <div className="card-body">
            {(loadError || departmentError || apiError) && (
              <div role="alert" className="alert alert-danger">{loadError || departmentError || apiError}</div>
            )}
            {!canSubmit && !loadError && !departmentError && <p role="status">Loading employee form…</p>}
            <form onSubmit={saveOrUpdateEmployee}>
              <fieldset disabled={!canSubmit}>
              <div className="row">
                <div className="form-group mb-3 col-md-6">
                  <label className="form-label">First Name</label>
                  <input
                    type="text"
                    name="firstName"
                    placeholder="Enter first name"
                    value={form.firstName}
                    className={`form-control ${errors.firstName ? 'is-invalid' : ''}`}
                    onChange={handleChange}
                  />
                  {errors.firstName && <div className="invalid-feedback">{errors.firstName}</div>}
                </div>

                <div className="form-group mb-3 col-md-6">
                  <label className="form-label">Last Name</label>
                  <input
                    type="text"
                    name="lastName"
                    placeholder="Enter last name"
                    value={form.lastName}
                    className={`form-control ${errors.lastName ? 'is-invalid' : ''}`}
                    onChange={handleChange}
                  />
                  {errors.lastName && <div className="invalid-feedback">{errors.lastName}</div>}
                </div>
              </div>

              <div className="row">
                <div className="form-group mb-3 col-md-6">
                  <label className="form-label">Email</label>
                  <input
                    type="email"
                    name="email"
                    placeholder="Enter email"
                    value={form.email}
                    className={`form-control ${errors.email ? 'is-invalid' : ''}`}
                    onChange={handleChange}
                  />
                  {errors.email && <div className="invalid-feedback">{errors.email}</div>}
                </div>

                <div className="form-group mb-3 col-md-6">
                  <label className="form-label">Phone</label>
                  <input
                    type="text"
                    name="phone"
                    placeholder="e.g. +911234567890"
                    value={form.phone}
                    className={`form-control ${errors.phone ? 'is-invalid' : ''}`}
                    onChange={handleChange}
                  />
                  {errors.phone && <div className="invalid-feedback">{errors.phone}</div>}
                </div>
              </div>

              <div className="row">
                <div className="form-group mb-3 col-md-6">
                  <label className="form-label">Designation</label>
                  <input
                    type="text"
                    name="designation"
                    placeholder="e.g. Software Engineer"
                    value={form.designation}
                    className="form-control"
                    onChange={handleChange}
                  />
                </div>

                <div className="form-group mb-3 col-md-6">
                  <label className="form-label">Salary</label>
                  <input
                    type="number"
                    step="0.01"
                    name="salary"
                    placeholder="e.g. 75000"
                    value={form.salary}
                    className={`form-control ${errors.salary ? 'is-invalid' : ''}`}
                    onChange={handleChange}
                  />
                  {errors.salary && <div className="invalid-feedback">{errors.salary}</div>}
                </div>
              </div>

              <div className="row">
                <div className="form-group mb-3 col-md-4">
                  <label className="form-label">Status</label>
                  <select
                    name="status"
                    className="form-select"
                    value={form.status}
                    onChange={handleChange}
                  >
                    {STATUS_OPTIONS.map((s) => (
                      <option key={s} value={s}>{s.replace('_', ' ')}</option>
                    ))}
                  </select>
                </div>

                <div className="form-group mb-3 col-md-4">
                  <label className="form-label">Joining Date</label>
                  <input
                    type="date"
                    name="joiningDate"
                    value={form.joiningDate}
                    className="form-control"
                    onChange={handleChange}
                  />
                </div>

                <div className="form-group mb-3 col-md-4">
                  <label className="form-label">Department</label>
                  <select
                    name="departmentId"
                    className="form-select"
                    value={form.departmentId}
                    onChange={handleChange}
                  >
                    <option value="">-- None --</option>
                    {departments.map((d) => (
                      <option key={d.id} value={d.id}>{d.name}</option>
                    ))}
                  </select>
                </div>
              </div>

              </fieldset>
              <button type="submit" className="btn btn-success" disabled={!canSubmit}>Submit</button>
              <button
                type="button"
                className="btn btn-secondary ms-2"
                onClick={() => navigator('/employees')}
              >
                Cancel
              </button>
            </form>
          </div>
        </div>
      </div>
    </div>
  )
}

export default EmployeeComponent
