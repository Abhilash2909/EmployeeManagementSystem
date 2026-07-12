import { useCallback, useEffect, useState } from 'react'
import { listEmployees, deleteEmployee } from '../services/EmployeeService'
import { listDepartments } from '../services/DepartmentService'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

const PAGE_SIZE = 8
const STATUS_OPTIONS = ['ACTIVE', 'INACTIVE', 'ON_LEAVE', 'TERMINATED']

const ListEmployeeComponent = () => {
  const [employees, setEmployees] = useState([])
  const [departments, setDepartments] = useState([])
  const [pageNo, setPageNo] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [keyword, setKeyword] = useState('')
  const [departmentId, setDepartmentId] = useState('')
  const [status, setStatus] = useState('')
  const [loading, setLoading] = useState(false)

  const navigator = useNavigate()
  const { isAdmin, isManager } = useAuth()
  const canManage = isAdmin || isManager

  const fetchEmployees = useCallback(() => {
    setLoading(true)
    listEmployees({
      pageNo,
      pageSize: PAGE_SIZE,
      sortBy: 'id',
      sortDir: 'asc',
      keyword: keyword || undefined,
      departmentId: departmentId || undefined,
      status: status || undefined,
    })
      .then((response) => {
        const data = response.data
        setEmployees(data.content || [])
        setTotalPages(data.totalPages || 0)
        setTotalElements(data.totalElements || 0)
      })
      .catch((error) => console.error(error))
      .finally(() => setLoading(false))
  }, [pageNo, keyword, departmentId, status])

  useEffect(() => {
    fetchEmployees()
  }, [fetchEmployees])

  useEffect(() => {
    listDepartments()
      .then((response) => setDepartments(response.data))
      .catch((error) => console.error(error))
  }, [])

  function removeEmployee(id) {
    if (!window.confirm('Delete this employee?')) return
    deleteEmployee(id)
      .then(() => fetchEmployees())
      .catch((error) => console.error(error))
  }

  function resetToFirstPage(setter) {
    return (value) => {
      setPageNo(0)
      setter(value)
    }
  }

  return (
    <div className="container mt-4">
      <h2 className="text-center mb-3">List of Employees</h2>

      <div className="row g-2 mb-3 align-items-end">
        <div className="col-md-4">
          <label className="form-label">Search</label>
          <input
            type="text"
            className="form-control"
            placeholder="Name or email..."
            value={keyword}
            onChange={(e) => resetToFirstPage(setKeyword)(e.target.value)}
          />
        </div>
        <div className="col-md-3">
          <label className="form-label">Department</label>
          <select
            className="form-select"
            value={departmentId}
            onChange={(e) => resetToFirstPage(setDepartmentId)(e.target.value)}
          >
            <option value="">All</option>
            {departments.map((d) => (
              <option key={d.id} value={d.id}>{d.name}</option>
            ))}
          </select>
        </div>
        <div className="col-md-3">
          <label className="form-label">Status</label>
          <select
            className="form-select"
            value={status}
            onChange={(e) => resetToFirstPage(setStatus)(e.target.value)}
          >
            <option value="">All</option>
            {STATUS_OPTIONS.map((s) => (
              <option key={s} value={s}>{s.replace('_', ' ')}</option>
            ))}
          </select>
        </div>
        <div className="col-md-2">
          {canManage && (
            <button className="btn btn-primary w-100" onClick={() => navigator('/add-employee')}>
              Add Employee
            </button>
          )}
        </div>
      </div>

      <table className="table table-striped table-bordered">
        <thead>
          <tr>
            <th>Id</th>
            <th>Name</th>
            <th>Email</th>
            <th>Designation</th>
            <th>Department</th>
            <th>Status</th>
            {canManage && <th>Actions</th>}
          </tr>
        </thead>
        <tbody>
          {employees.map((employee) => (
            <tr key={employee.id}>
              <td>{employee.id}</td>
              <td>{employee.firstName} {employee.lastName}</td>
              <td>{employee.email}</td>
              <td>{employee.designation || '-'}</td>
              <td>{employee.departmentName || '-'}</td>
              <td>
                <span className={`badge ${employee.status === 'ACTIVE' ? 'bg-success' : 'bg-secondary'}`}>
                  {employee.status}
                </span>
              </td>
              {canManage && (
                <td>
                  <button className="btn btn-info btn-sm" onClick={() => navigator(`/edit-employee/${employee.id}`)}>
                    Update
                  </button>
                  <button
                    className="btn btn-danger btn-sm ms-2"
                    onClick={() => removeEmployee(employee.id)}
                  >
                    Delete
                  </button>
                </td>
              )}
            </tr>
          ))}
          {!loading && employees.length === 0 && (
            <tr>
              <td colSpan={canManage ? 7 : 6} className="text-center text-muted">
                No employees found
              </td>
            </tr>
          )}
        </tbody>
      </table>

      <div className="d-flex justify-content-between align-items-center">
        <span className="text-muted">{totalElements} employee(s)</span>
        <nav>
          <ul className="pagination mb-0">
            <li className={`page-item ${pageNo === 0 ? 'disabled' : ''}`}>
              <button className="page-link" onClick={() => setPageNo(pageNo - 1)}>Previous</button>
            </li>
            {Array.from({ length: totalPages }, (_, i) => (
              <li key={i} className={`page-item ${i === pageNo ? 'active' : ''}`}>
                <button className="page-link" onClick={() => setPageNo(i)}>{i + 1}</button>
              </li>
            ))}
            <li className={`page-item ${pageNo >= totalPages - 1 ? 'disabled' : ''}`}>
              <button className="page-link" onClick={() => setPageNo(pageNo + 1)}>Next</button>
            </li>
          </ul>
        </nav>
      </div>
    </div>
  )
}

export default ListEmployeeComponent
