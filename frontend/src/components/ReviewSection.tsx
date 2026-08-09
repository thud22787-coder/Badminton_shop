import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { reviewsApi } from '../api/reviews';
import { adminReviewsApi } from '../api/admin';
import { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { formatDateTime } from '../utils/format';
import { Button } from './ui/Button';
import { ErrorMessage } from './ui/ErrorMessage';
import { Spinner } from './ui/Spinner';
import { Pagination } from './ui/Pagination';

export function ReviewSection({ slug }: { slug: string }) {
  const { user, isAuthenticated, isStaffOrAdmin } = useAuth();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [showForm, setShowForm] = useState(false);
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [error, setError] = useState<string | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ['reviews', slug, page],
    queryFn: () => reviewsApi.listByProduct(slug, page, 10),
  });

  const myReview = data?.content.find((r) => r.userId === user?.id);

  const createMutation = useMutation({
    mutationFn: () => reviewsApi.create(slug, { rating, comment: comment || undefined }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['reviews', slug] });
      queryClient.invalidateQueries({ queryKey: ['product', slug] });
      setShowForm(false);
      setComment('');
      setError(null);
    },
    onError: (err) => setError(extractErrorMessage(err)),
  });

  const deleteMutation = useMutation({
    mutationFn: (id: number) => reviewsApi.remove(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['reviews', slug] });
      queryClient.invalidateQueries({ queryKey: ['product', slug] });
    },
  });

  /** STAFF/ADMIN xóa review VI PHẠM của bất kỳ ai (kiểm duyệt) — khác endpoint với tự xóa. */
  const moderateMutation = useMutation({
    mutationFn: (id: number) => adminReviewsApi.remove(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['reviews', slug] });
      queryClient.invalidateQueries({ queryKey: ['product', slug] });
    },
  });

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    createMutation.mutate();
  }

  return (
    <section className="mt-10">
      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-bold text-gray-900">Đánh giá sản phẩm</h2>
        {isAuthenticated && !myReview && !showForm && (
          <Button variant="secondary" onClick={() => setShowForm(true)}>
            Viết đánh giá
          </Button>
        )}
      </div>

      {showForm && (
        <form onSubmit={handleSubmit} className="mb-6 flex flex-col gap-3 rounded-xl border border-gray-200 bg-white p-4">
          {error && <ErrorMessage message={error} />}
          <div className="flex items-center gap-2">
            <span className="text-sm text-gray-700">Điểm đánh giá:</span>
            {[1, 2, 3, 4, 5].map((n) => (
              <button
                type="button"
                key={n}
                onClick={() => setRating(n)}
                className={`text-xl ${n <= rating ? 'text-amber-500' : 'text-gray-300'}`}
              >
                ★
              </button>
            ))}
          </div>
          <textarea
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            placeholder="Chia sẻ cảm nhận của bạn (tùy chọn)..."
            maxLength={2000}
            rows={3}
            className="rounded-lg border border-gray-300 px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-brand-500"
          />
          <div className="flex gap-2">
            <Button type="submit" loading={createMutation.isPending}>
              Gửi đánh giá
            </Button>
            <Button type="button" variant="ghost" onClick={() => setShowForm(false)}>
              Hủy
            </Button>
          </div>
        </form>
      )}

      {isLoading && <Spinner />}

      {data && data.content.length === 0 && (
        <p className="py-6 text-center text-sm text-gray-500">Chưa có đánh giá nào cho sản phẩm này.</p>
      )}

      {data && data.content.length > 0 && (
        <>
          <ul className="flex flex-col gap-4">
            {data.content.map((review) => (
              <li key={review.id} className="rounded-xl border border-gray-200 bg-white p-4">
                <div className="flex items-start justify-between">
                  <div>
                    <p className="font-medium text-gray-900">{review.userFullName}</p>
                    <span className="text-amber-500">{'★'.repeat(review.rating)}</span>
                    <span className="text-gray-300">{'★'.repeat(5 - review.rating)}</span>
                  </div>
                  <span className="text-xs text-gray-400">{formatDateTime(review.createdAt)}</span>
                </div>
                {review.comment && <p className="mt-2 text-sm text-gray-700">{review.comment}</p>}
                {review.userId === user?.id && (
                  <button
                    className="mt-2 text-xs text-red-600 hover:underline"
                    onClick={() => deleteMutation.mutate(review.id)}
                  >
                    Xóa đánh giá của tôi
                  </button>
                )}
                {review.userId !== user?.id && isStaffOrAdmin && (
                  <button
                    className="mt-2 text-xs text-red-600 hover:underline"
                    onClick={() => moderateMutation.mutate(review.id)}
                  >
                    Xóa (kiểm duyệt vi phạm)
                  </button>
                )}
              </li>
            ))}
          </ul>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}
    </section>
  );
}
