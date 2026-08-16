import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import { LoadingSpinner, PageLoader } from '@/components/common/LoadingSpinner'

describe('LoadingSpinner', () => {
  it('renders without crashing', () => {
    render(<LoadingSpinner />)
    expect(screen.getByRole('status')).toBeInTheDocument()
  })

  it('exposes the expected accessibility attributes', () => {
    render(<LoadingSpinner />)
    const spinner = screen.getByRole('status')
    expect(spinner).toHaveAttribute('aria-label', 'Loading')
    expect(screen.getByText('Loading...')).toBeInTheDocument()
  })

  it('applies the size classes for each size variant', () => {
    const { rerender } = render(<LoadingSpinner size="sm" />)
    expect(screen.getByRole('status')).toHaveClass('h-4', 'w-4')

    rerender(<LoadingSpinner size="md" />)
    expect(screen.getByRole('status')).toHaveClass('h-8', 'w-8')

    rerender(<LoadingSpinner size="lg" />)
    expect(screen.getByRole('status')).toHaveClass('h-12', 'w-12')

    rerender(<LoadingSpinner size="xl" />)
    expect(screen.getByRole('status')).toHaveClass('h-16', 'w-16')
  })

  it('spins and shows the sr-only loading text', () => {
    render(<LoadingSpinner />)
    const spinner = screen.getByRole('status')
    expect(spinner).toHaveClass('animate-spin')
    expect(spinner.querySelector('.sr-only')).toHaveTextContent('Loading...')
  })

  it('applies a custom className to the wrapper', () => {
    render(<LoadingSpinner className="my-custom-class" />)
    expect(screen.getByRole('status').parentElement).toHaveClass('my-custom-class')
  })
})

describe('PageLoader', () => {
  it('shows the default message when none is provided', () => {
    render(<PageLoader />)
    // The sr-only spinner text and the visible message paragraph both read
    // "Loading..." when no custom message is supplied.
    expect(screen.getAllByText('Loading...')).toHaveLength(2)
    expect(screen.getByRole('status')).toBeInTheDocument()
  })

  it('shows a custom message when provided', () => {
    render(<PageLoader message="Fetching your dashboard..." />)
    expect(screen.getByText('Fetching your dashboard...')).toBeInTheDocument()
  })
})
