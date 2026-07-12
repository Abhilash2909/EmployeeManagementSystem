import { useEffect, useState } from 'react'
import { createDepartment, getDepartment, updateDepartment } from '../services/DepartmentService'
import { useNavigate, useParams } from 'react-router-dom'

const DepartmentComponent = () => {
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [errors, setErrors] = useState({})
  const [apiError, setApiError] = useState('')

  const { id } = useParams()
  const navigator = useNavigate()

  useEffect(() => {
    if (id) {
      getDepartment(id)
        .then((response) => {
          setName(response.data.name || '')
          setDescription(response.data.description || '')
        })
        .catch((error) => console.error(error))
    }
  }, [id])

  const saveOrUpdate = (e) => {
    e.preventDefault()
    setApiError('')

    if (!name.trim()) {
      setErrors({ name: 'Department name is required' })
      return
    }
    setErrors({})

    const payload = { name, description: description || null }
    const action = id ? updateDepartment(id, payload) : createDepartment(payload)

    action
      .then(() => navigator('/departments'))
      .catch((error) => {
        const data = error.response?.data
        if (data?.validationErrors) {
          setErrors(data.validationErrors)
        } else {
          setApiError(data?.message || 'Something went wrong. Please try again.')
        }
      })
  }

  return (
    <div className="container">
      <br />
      <div className="row">
        <div className="card col-md-6 offset-md-3">
          <h2 className="text-center mt-3">{id ? 'Update Department' : 'Add Department'}</h2>
          <div className="card-body">
            {apiError && <div className="alert alert-danger">{apiError}</div>}
            <form onSubmit={saveOrUpdate}>
              <div className="form-group mb-3">
                <label className="form-label">Name</label>
                <input
                  type="text"
                  placeholder="e.g. Engineering"
                  value={name}
                  className={`form-control ${errors.name ? 'is-invalid' : ''}`}
                  onChange={(e) => setName(e.target.value)}
                />
                {errors.name && <div className="invalid-feedback">{errors.name}</div>}
              </div>

              <div className="form-group mb-3">
                <label className="form-label">Description</label>
                <textarea
                  placeholder="Short description"
                  value={description}
                  className={`form-control ${errors.description ? 'is-invalid' : ''}`}
                  rows={3}
                  onChange={(e) => setDescription(e.target.value)}
                />
                {errors.description && <div className="invalid-feedback">{errors.description}</div>}
              </div>

              <button type="submit" className="btn btn-success">Submit</button>
              <button
                type="button"
                className="btn btn-secondary ms-2"
                onClick={() => navigator('/departments')}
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

export default DepartmentComponent
