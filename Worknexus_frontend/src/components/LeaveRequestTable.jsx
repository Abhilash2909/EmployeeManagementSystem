import PropTypes from 'prop-types'

const statuses = {
  PENDING: ['Pending', 'text-bg-warning'],
  APPROVED: ['Approved', 'text-bg-success'],
  REJECTED: ['Rejected', 'text-bg-secondary'],
}

const LeaveRequestTable = ({ requests, renderDecision }) => {
  if (!requests.length) return <p className="text-muted">No leave requests.</p>

  return (
    <div className="table-responsive">
      <table className="table table-striped align-middle">
        <thead>
          <tr>
            {renderDecision && <th scope="col">Employee</th>}
            <th scope="col">Start date</th>
            <th scope="col">End date</th>
            <th scope="col">Working days</th>
            <th scope="col">Status</th>
            <th scope="col">Decided on</th>
            {renderDecision && <th scope="col">Actions</th>}
          </tr>
        </thead>
        <tbody>
          {requests.map((request) => {
            const [label, color] = statuses[request.status]
            return (
              <tr key={request.id}>
                {renderDecision && <th scope="row">{request.employeeName}</th>}
                <td><time dateTime={request.startDate}>{request.startDate}</time></td>
                <td><time dateTime={request.endDate}>{request.endDate}</time></td>
                <td>{request.days}</td>
                <td><span className={`badge ${color}`}>{label}</span></td>
                <td>{request.decidedAt ? <time dateTime={request.decidedAt}>{request.decidedAt.slice(0, 10)}</time> : '—'}</td>
                {renderDecision && <td>{request.status === 'PENDING' && renderDecision(request.id)}</td>}
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}

LeaveRequestTable.propTypes = {
  requests: PropTypes.arrayOf(PropTypes.shape({
    id: PropTypes.number.isRequired,
    employeeName: PropTypes.string,
    startDate: PropTypes.string.isRequired,
    endDate: PropTypes.string.isRequired,
    days: PropTypes.number.isRequired,
    status: PropTypes.oneOf(Object.keys(statuses)).isRequired,
    decidedAt: PropTypes.string,
  })).isRequired,
  renderDecision: PropTypes.func,
}

export default LeaveRequestTable
