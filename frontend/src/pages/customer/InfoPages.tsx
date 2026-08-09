import { Link } from 'react-router-dom';
import type { ReactNode } from 'react';

/**
 * Các trang thông tin tĩnh (giới thiệu, chính sách, liên hệ) — nội dung demo, gom chung 1 file
 * vì đều chỉ là văn bản, chưa cần tách CMS. Khi có nội dung thật nên chuyển sang quản lý ở admin.
 */
function InfoLayout({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="mx-auto max-w-3xl">
      <nav className="mb-4 text-sm text-gray-500">
        <Link to="/" className="hover:text-brand-600">
          Trang chủ
        </Link>
        <span className="mx-2">/</span>
        <span className="text-gray-700">{title}</span>
      </nav>
      <h1 className="text-2xl font-bold text-gray-900">{title}</h1>
      <div className="mt-6 flex flex-col gap-6 rounded-xl border border-gray-200 bg-white p-6 text-sm leading-relaxed text-gray-700">
        {children}
      </div>
    </div>
  );
}

function Section({ heading, children }: { heading: string; children: ReactNode }) {
  return (
    <section>
      <h2 className="mb-2 text-base font-semibold text-gray-900">{heading}</h2>
      {children}
    </section>
  );
}

export function AboutPage() {
  return (
    <InfoLayout title="Giới thiệu">
      <p className="rounded-lg bg-amber-50 p-3 text-amber-800">
        Đây là dự án demo phục vụ học tập — không phải cửa hàng có thật. Mọi thông tin liên hệ,
        chính sách và đơn hàng trên trang đều là dữ liệu mẫu.
      </p>
      <Section heading="Về Badminton Shop">
        <p>
          Badminton Shop là website thương mại điện tử chuyên các sản phẩm cầu lông: vợt, giày,
          quả cầu, túi và balo, cước căng vợt, quấn cán, đồ bảo hộ và trang phục thi đấu.
        </p>
      </Section>
      <Section heading="Thương hiệu phân phối">
        <p>
          Yonex, Victor, Li-Ning, Mizuno, Kumpoo, Kawasaki và LP Support — trải đủ các phân khúc
          từ người mới tập chơi đến vận động viên thi đấu.
        </p>
      </Section>
      <Section heading="Vì sao chọn chúng tôi">
        <ul className="list-inside list-disc space-y-1">
          <li>Sản phẩm chính hãng, đầy đủ tem nhãn nhập khẩu</li>
          <li>Tư vấn chọn vợt theo trình độ, lối chơi và ngân sách</li>
          <li>Căng vợt miễn phí khi mua vợt tại shop</li>
          <li>Đổi trả trong 7 ngày với lỗi từ nhà sản xuất</li>
        </ul>
      </Section>
    </InfoLayout>
  );
}

export function PolicyPage() {
  return (
    <InfoLayout title="Chính sách đổi trả & vận chuyển">
      <p className="rounded-lg bg-amber-50 p-3 text-amber-800">
        Nội dung demo phục vụ dự án học tập — không có giá trị pháp lý.
      </p>
      <Section heading="Vận chuyển">
        <ul className="list-inside list-disc space-y-1">
          <li>Nội thành Hà Nội / TP.HCM: giao trong 24 giờ làm việc</li>
          <li>Các tỉnh thành khác: 2 – 4 ngày làm việc</li>
          <li>Miễn phí vận chuyển cho đơn hàng từ 1.000.000đ</li>
        </ul>
      </Section>
      <Section heading="Đổi trả">
        <ul className="list-inside list-disc space-y-1">
          <li>Đổi trả trong 7 ngày kể từ khi nhận hàng</li>
          <li>Sản phẩm còn nguyên tem, nhãn, chưa qua sử dụng</li>
          <li>Lỗi từ nhà sản xuất: đổi mới miễn phí, shop chịu phí vận chuyển</li>
          <li>Không áp dụng đổi trả với quả cầu đã mở hộp và cước đã căng lên vợt</li>
        </ul>
      </Section>
      <Section heading="Thanh toán">
        <ul className="list-inside list-disc space-y-1">
          <li>Thanh toán khi nhận hàng (COD)</li>
          <li>Thanh toán trực tuyến qua VNPay (môi trường sandbox trong bản demo này)</li>
        </ul>
      </Section>
      <Section heading="Bảo hành">
        <p>
          Vợt được bảo hành nứt gãy khung theo chính sách của từng hãng (thường 3 – 6 tháng, không
          áp dụng cho lỗi do va đập khi chơi). Giày và phụ kiện bảo hành lỗi kỹ thuật 1 tháng.
        </p>
      </Section>
    </InfoLayout>
  );
}

export function ContactPage() {
  return (
    <InfoLayout title="Liên hệ">
      <p className="rounded-lg bg-amber-50 p-3 text-amber-800">
        Thông tin liên hệ bên dưới là dữ liệu mẫu của dự án demo, không kết nối tới tổng đài thật.
      </p>
      <Section heading="Thông tin liên hệ">
        <ul className="space-y-1">
          <li>
            <strong>Hotline:</strong> 1900 1234 (8:00 – 21:00 tất cả các ngày)
          </li>
          <li>
            <strong>Email:</strong> hotro@badmintonshop.vn
          </li>
          <li>
            <strong>Địa chỉ:</strong> 123 Đường Cầu Lông, Quận 1, TP. Hồ Chí Minh
          </li>
        </ul>
      </Section>
      <Section heading="Hỗ trợ đơn hàng">
        <p>
          Đã đặt hàng và muốn kiểm tra trạng thái? Xem tại{' '}
          <Link to="/orders" className="font-medium text-brand-600 hover:underline">
            Đơn hàng của tôi
          </Link>
          .
        </p>
      </Section>
    </InfoLayout>
  );
}
