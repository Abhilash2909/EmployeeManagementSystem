import { useEffect, useState } from 'react'
import { listDepartments, deleteDepartment } from '../services/DepartmentService'
import { useNavigate } from 'react-router-dom'

const ListDepartmentComponent = () => {
  const [departments, setDepartments] = useState([])
  const [error, setError] = useState('')
  const navigator = useNavigate()

  const fetchDepartments = () => {
    setError('')
    listDepartments()
      .then((response) => setDepartments(response.data))
      .catch((error) => setError(error.response?.data?.message || 'Could not load departments.'))
  }

  useEffect(() => {
    fetchDepartments()
  }, [])

  const removeDepartment = (id) => {
    if (!window.confirm('Delete this department?')) return
    setError('')
    deleteDepartment(id)
      .then(() => fetchDepartments())
      .catch((error) => setError(error.response?.data?.message || 'Could not delete the department'))
  }

  return (
    <div className="container mt-4">
      <h2 className="text-center mb-3">Departments</h2>
      <button className="btn btn-primary mb-2" onClick={() => navigator('/add-department')}>
        Add Department
      </button>
      {error && <div role="alert" className="alert alert-danger">{error}</div>}
      <table className="table table-striped table-bordered">
        <thead>
          <tr>
            <th>Id</th>
            <th>Name</th>
            <th>Description</th>
            <th>Employees</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          {departments.map((dept) => (
            <tr key={dept.id}>
              <td>{dept.id}</td>
              <td>{dept.name}</td>
              <td>{dept.description || '-'}</td>
              <td>{dept.employeeCount ?? 0}</td>
              <td>
                <button className="btn btn-info btn-sm" onClick={() => navigator(`/edit-department/${dept.id}`)}>
                  Update
                </button>
                <button className="btn btn-danger btn-sm ms-2" onClick={() => removeDepartment(dept.id)}>
                  Delete
                </button>
              </td>
            </tr>
          ))}
          {departments.length === 0 && (
            <tr>
              <td colSpan={5} className="text-center text-muted">No departments found</td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  )
}

export default ListDepartmentComponent
