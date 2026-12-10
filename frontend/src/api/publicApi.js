import axiosClient from './axiosClient'

const publicApi = {
  getKhoiLop: () => axiosClient.get('/public/khoi-lop'),
  getTinTuc: (soLuong = 6) => axiosClient.get('/public/tin-tuc', { params: { soLuong } }),
  getTin: (ma) => axiosClient.get(`/public/tin-tuc/${ma}`),
}

export default publicApi
