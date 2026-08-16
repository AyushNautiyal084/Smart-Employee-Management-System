import { describe, it, expect, vi, afterEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { ErrorBoundary } from '@/components/common/ErrorBoundary'

function Bomb(): never {
  throw new Error('Boom!')
}

describe('ErrorBoundary', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('renders children normally when no error occurs', () => {
    render(
      <ErrorBoundary>
        <div>Healthy Content</div>
      </ErrorBoundary>
    )
    expect(screen.getByText('Healthy Content')).toBeInTheDocument()
    expect(screen.queryByText('Something went wrong')).not.toBeInTheDocument()
  })

  it('catches a render error and shows the fallback UI', () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {})

    render(
      <ErrorBoundary>
        <Bomb />
      </ErrorBoundary>
    )

    expect(screen.getByText('Something went wrong')).toBeInTheDocument()
    expect(screen.getByText(/An unexpected error occurred/)).toBeInTheDocument()
    // The original error message is surfaced to help with debugging.
    expect(screen.getByText('Boom!')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Try Again/i })).toBeInTheDocument()

    expect(consoleError).toHaveBeenCalled()
  })

  it('renders a custom fallback when provided', () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})

    render(
      <ErrorBoundary fallback={<div>Custom Fallback</div>}>
        <Bomb />
      </ErrorBoundary>
    )

    expect(screen.getByText('Custom Fallback')).toBeInTheDocument()
    expect(screen.queryByText('Something went wrong')).not.toBeInTheDocument()
  })

  it('recovers after retrying when the error clears', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    const user = userEvent.setup()

    let shouldThrow = true
    function Flaky() {
      if (shouldThrow) throw new Error('Boom!')
      return <div>Recovered Content</div>
    }

    render(
      <ErrorBoundary>
        <Flaky />
      </ErrorBoundary>
    )

    expect(screen.getByText('Something went wrong')).toBeInTheDocument()

    // The underlying failure is resolved, then the user retries.
    shouldThrow = false
    await user.click(screen.getByRole('button', { name: /Try Again/i }))

    expect(screen.getByText('Recovered Content')).toBeInTheDocument()
    expect(screen.queryByText('Something went wrong')).not.toBeInTheDocument()
  })
})
