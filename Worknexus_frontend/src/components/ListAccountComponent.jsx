import { useCallback, useEffect, useState } from 'react'
import { listUnlinkedAccounts, approveAccount, rejectAccount } from '../services/AccountService'
import { listEmployees } from '../services/EmployeeService'

const ListAccountComponent = () => {
  const [accounts, setAccounts] = useState([])
  const [employees, setEmployees] = useState([])
  const [choices, setChoices] = useState({})
  const [error, setError] = useState('')

  const showError = useCallback(
    (fallback) => (err) => setError(err.response?.data?.message || fallback),
    []
  )

  const fetchAccounts = useCallback(() => {
    listUnlinkedAccounts()
      .then((response) => setAccounts(response.data))
      .catch(showError('Could not load accounts'))
  }, [showError])

  useEffect(() => {
    fetchAccounts()
    let active = true
    async function loadEmployees() {
      const params = { pageSize: 100, sortBy: 'id', sortDir: 'asc' }
      const employees = []
      let pageNo = 0
      try {
        while (active) {
          const { data } = await listEmployees({ ...params, pageNo })
          employees.push(...data.content)
          pageNo += 1
          if (pageNo >= data.totalPages) break
        }
        if (active) setEmployees(employees)
      } catch (error) {
        if (active) showError('Could not load employees')(error)
      }
    }
    loadEmployees()
    return () => { active = false }
  }, [fetchAccounts, showError])

  // Suggest the employee with the same email; the admin still has to confirm it
  const choiceFor = (account) => ({
    employeeId: employees.find((e) => e.email.toLowerCase() === account.email.toLowerCase())?.id ?? '',
    role: account.role,
    ...choices[account.id],
  })

  const updateChoice = (id, change) =>
    setChoices((current) => ({ ...current, [id]: { ...current[id], ...change } }))

  const approve = (account) => {
    const { employeeId, role } = choiceFor(account)
    setError('')
    approveAccount(account.id, { employeeId: Number(employeeId), role })
      .then(() => fetchAccounts())
      .catch(showError('Could not approve the account'))
  }

  const reject = (id) => {
    if (!window.confirm('Reject and remove this account?')) return
    setError('')
    rejectAccount(id)
      .then(() => fetchAccounts())
      .catch(showError('Could not reject the account'))
  }

  return (
    <div className="container mt-4">
      <h2 className="text-center mb-3">Account Approvals</h2>
      <p className="text-muted">
        Link each account to its employee record. Create the employee first if it is not listed.
      </p>
      {error && <div className="alert alert-danger">{error}</div>}
      <table className="table table-striped table-bordered align-middle">
        <thead>
          <tr>
            <th>Username</th>
            <th>Email</th>
            <th>State</th>
            <th>Employee</th>
            <th>Role</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          {accounts.map((account) => (
            <tr key={account.id}>
              <td>{account.username}</td>
              <td>{account.email}</td>
              <td>{account.pending ? 'Waiting for approval' : 'Active, not linked'}</td>
              <td>
                <select
                  className="form-select"
                  aria-label={`Employee for ${account.username}`}
                  value={choiceFor(account).employeeId}
                  onChange={(e) => updateChoice(account.id, { employeeId: e.target.value })}
                >
                  <option value="">Select employee</option>
                  {employees.map((e) => (
                    <option key={e.id} value={e.id}>{e.firstName} {e.lastName} ({e.email})</option>
                  ))}
                </select>
              </td>
              <td>
                <select
                  className="form-select"
                  aria-label={`Role for ${account.username}`}
                  value={choiceFor(account).role}
                  onChange={(e) => updateChoice(account.id, { role: e.target.value })}
                >
                  <option value="ROLE_EMPLOYEE">Employee</option>
                  <option value="ROLE_MANAGER">Manager</option>
                </select>
              </td>
              <td className="text-nowrap">
                <button
                  className="btn btn-success btn-sm"
                  disabled={!choiceFor(account).employeeId}
                  onClick={() => approve(account)}
                >
                  Approve
                </button>
                {account.pending && (
                  <button className="btn btn-danger btn-sm ms-2" onClick={() => reject(account.id)}>
                    Reject
                  </button>
                )}
              </td>
            </tr>
          ))}
          {accounts.length === 0 && (
            <tr>
              <td colSpan={6} className="text-center text-muted">No accounts need attention</td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  )
}

export default ListAccountComponent
