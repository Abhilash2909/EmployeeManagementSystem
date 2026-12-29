import { useEffect, useState } from 'react'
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
  const [directoryError, setDirectoryError] = useState('')
  const [actionError, setActionError] = useState('')
  const [loading, setLoading] = useState(false)
  const [refreshVersion, setRefreshVersion] = useState(0)

  const navigator = useNavigate()
  const { isAdmin, isManager } = useAuth()
  const canManage = isAdmin || isManager

  useEffect(() => {
    const controller = new AbortController()
    setLoading(true)
    setDirectoryError('')
    listEmployees({
      pageNo,
      pageSize: PAGE_SIZE,
      sortBy: 'id',
      sortDir: 'asc',
      keyword: keyword || undefined,
      departmentId: departmentId || undefined,
      status: status || undefined,
    }, controller.signal)
      .then((response) => {
        if (controller.signal.aborted) return
        const data = response.data
        if (pageNo > 0 && pageNo >= data.totalPages) {
          setPageNo(Math.max(0, data.totalPages - 1))
          return
        }
        setEmployees(data.content || [])
        setTotalPages(data.totalPages || 0)
        setTotalElements(data.totalElements || 0)
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setDirectoryError(error.response?.data?.message || 'Could not load the employee directory.')
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [pageNo, keyword, departmentId, status, refreshVersion])

  useEffect(() => {
    listDepartments()
      .then((response) => setDepartments(response.data))
      .catch((error) => setActionError(error.response?.data?.message || 'Could not load the department filter.'))
  }, [])

  function removeEmployee(id) {
    if (!window.confirm('Delete this employee?')) return
    setActionError('')
    deleteEmployee(id)
      .then(() => setRefreshVersion((version) => version + 1))
      .catch((error) => setActionError(error.response?.data?.message || 'Could not delete the employee.'))
  }

  function resetToFirstPage(setter) {
    return (value) => {
      setPageNo(0)
      setter(value)
    }
  }

  return (
    <main className="container directory-page">
      <div className="directory-heading">
        <div>
          <h1>Employee directory</h1>
          {!loading && !directoryError && (
            <p aria-live="polite">{totalElements} {totalElements === 1 ? 'employee' : 'employees'}</p>
          )}
        </div>
        {canManage && (
          <button className="btn btn-primary" onClick={() => navigator('/add-employee')}>
            Add Employee
          </button>
        )}
      </div>
      {directoryError && <div role="alert" className="alert alert-danger">{directoryError}</div>}
      {actionError && <div role="alert" className="alert alert-danger">{actionError}</div>}

      <div className="directory-surface">
        <div className="directory-filters">
          <div>
            <label className="form-label" htmlFor="directory-search">Search</label>
            <input
              id="directory-search"
              type="search"
              className="form-control"
              placeholder="Name or email..."
              value={keyword}
              onChange={(e) => resetToFirstPage(setKeyword)(e.target.value)}
            />
          </div>
          <div>
            <label className="form-label" htmlFor="directory-department">Department</label>
            <select
              id="directory-department"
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
          <div>
            <label className="form-label" htmlFor="directory-status">Status</label>
            <select
              id="directory-status"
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
        </div>

        <div className="table-responsive" role="region" aria-label="Employee results" tabIndex={0}>
          <table className="table align-middle directory-table">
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
                  <th scope="row" className="directory-person">{employee.firstName} {employee.lastName}</th>
                  <td>{employee.email}</td>
                  <td>{employee.designation || '-'}</td>
                  <td>{employee.departmentName || '-'}</td>
                  <td>
                    <span className={`directory-status ${employee.status === 'ACTIVE' ? 'is-active' : ''}`}>
                      {employee.status?.replaceAll('_', ' ') || '-'}
                    </span>
                  </td>
                  {canManage && (
                    <td className="text-nowrap">
                      <div className="d-inline-flex gap-2">
                        <button className="btn btn-outline-secondary btn-sm" onClick={() => navigator(`/edit-employee/${employee.id}`)}>
                          Update
                        </button>
                        <button className="btn btn-outline-danger btn-sm" onClick={() => removeEmployee(employee.id)}>
                          Delete
                        </button>
                      </div>
                    </td>
                  )}
                </tr>
              ))}
              {loading && employees.length === 0 && (
                <tr>
                  <td colSpan={canManage ? 7 : 6} className="text-center text-muted" role="status">
                    Loading employees…
                  </td>
                </tr>
              )}
              {!loading && !directoryError && employees.length === 0 && (
                <tr>
                  <td colSpan={canManage ? 7 : 6} className="text-center text-muted">
                    No employees found
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        <div className="directory-pagination">
          <nav aria-label="Employee directory pages">
            <ul className="pagination mb-0">
              <li className={`page-item ${pageNo === 0 ? 'disabled' : ''}`}>
                <button className="page-link" disabled={pageNo === 0} onClick={() => setPageNo(pageNo - 1)}>Previous</button>
              </li>
              {Array.from({ length: totalPages }, (_, i) => (
                <li key={i} className={`page-item ${i === pageNo ? 'active' : ''}`}>
                  <button className="page-link" aria-current={i === pageNo ? 'page' : undefined} onClick={() => setPageNo(i)}>{i + 1}</button>
                </li>
              ))}
              <li className={`page-item ${pageNo >= totalPages - 1 ? 'disabled' : ''}`}>
                <button className="page-link" disabled={pageNo >= totalPages - 1} onClick={() => setPageNo(pageNo + 1)}>Next</button>
              </li>
            </ul>
          </nav>
        </div>
      </div>
    </main>
  )
}

export default ListEmployeeComponent
